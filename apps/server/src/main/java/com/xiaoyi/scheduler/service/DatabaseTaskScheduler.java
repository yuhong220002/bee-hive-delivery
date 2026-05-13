package com.xiaoyi.scheduler.service;

import com.cronutils.model.Cron;
import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.model.time.ExecutionTime;
import com.cronutils.parser.CronParser;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.platformconfig.entity.PlatformConfig;
import com.xiaoyi.platformconfig.repository.PlatformConfigRepository;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.SchedulerConfigItem;
import com.xiaoyi.scheduler.enums.TaskRunStatus;
import com.xiaoyi.scheduler.enums.TaskTriggerType;
import com.xiaoyi.scheduler.repository.ScheduledTaskConfigRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

@Singleton
@RequiredArgsConstructor
public class DatabaseTaskScheduler {

    private static final CronParser CRON_PARSER = new CronParser(
        CronDefinitionBuilder.instanceDefinitionFor(CronType.QUARTZ)
    );

    private final PlatformConfigRepository platformConfigRepository;
    private final ScheduledTaskConfigService configService;
    private final ScheduledTaskConfigRepository configRepository;
    private final ScheduledTaskRunRepository runRepository;
    private final ScheduledTaskPlanningService planningService;
    private final TaskDispatcherService dispatcherService;
    private final TenantContextAccessor tenantContextAccessor;

    @PostConstruct
    public void init() {
        seedPlatformConfigs();
        configService.initDefaultConfigs();
    }

    public ScheduledTaskRun triggerTask(String taskCode, String tenantId) {
        ScheduledTaskConfig config = tenantContextAccessor.withTenantId(tenantId, () ->
            configRepository.findByTenantIdAndTaskCode(tenantId, taskCode)
                .orElseThrow(() -> new IllegalArgumentException("Task not found: " + taskCode))
        );
        if (!config.isAllowManualTrigger()) {
            throw new IllegalArgumentException("Task does not allow manual trigger: " + taskCode);
        }
        return planningService.createRunAndPlanChunks(config, config.getDefaultParamsJson(), TaskTriggerType.MANUAL);
    }

    public void planScheduledTasks(String tenantId) {
        tenantContextAccessor.withTenantId(tenantId, () -> {
            List<ScheduledTaskConfig> enabledConfigs = configRepository.findByTenantIdAndEnabledOrderByTaskCodeAsc(tenantId, true);
            ZonedDateTime now = ZonedDateTime.now();
            for (ScheduledTaskConfig config : enabledConfigs) {
                if (shouldTriggerNow(tenantId, config, now)) {
                    planningService.createRunAndPlanChunks(config, config.getDefaultParamsJson(), TaskTriggerType.SCHEDULED);
                }
            }
        });
    }

    public void dispatchDueChunks(String tenantId) {
        dispatcherService.dispatchDueChunks(tenantId);
    }

    private boolean shouldTriggerNow(String tenantId, ScheduledTaskConfig config, ZonedDateTime now) {
        Cron cron = CRON_PARSER.parse(config.getCronExpression());
        ExecutionTime executionTime = ExecutionTime.forCron(cron);
        Optional<ZonedDateTime> lastExecutionOpt = executionTime.lastExecution(now);
        if (lastExecutionOpt.isEmpty()) {
            return false;
        }
        LocalDateTime lastExecution = lastExecutionOpt.get().toLocalDateTime();

        long elapsedSeconds = Duration.between(lastExecution, now.toLocalDateTime()).getSeconds();
        if (elapsedSeconds > 35) {
            return false;
        }

        Optional<LocalDateTime> latestRun = tenantContextAccessor.withTenantId(tenantId, () ->
            runRepository.findByTenantIdAndTaskCodeOrderByCreatedTimeDesc(tenantId, config.getTaskCode(), io.micronaut.data.model.Pageable.from(0, 1))
                .getContent()
                .stream()
                .findFirst()
                .map(ScheduledTaskRun::getCreatedTime)
        );

        if (latestRun.isEmpty()) {
            return !hasOverlapConflict(tenantId, config);
        }

        if (!latestRun.get().isBefore(lastExecution)) {
            return false;
        }

        return !hasOverlapConflict(tenantId, config);
    }

    private boolean hasOverlapConflict(String tenantId, ScheduledTaskConfig config) {
        if (config.isAllowOverlap()) {
            return false;
        }
        return tenantContextAccessor.withTenantId(tenantId, () ->
            runRepository.existsByTenantIdAndTaskCodeAndStatusIn(
                tenantId,
                config.getTaskCode(),
                List.of(TaskRunStatus.PENDING, TaskRunStatus.PLANNING, TaskRunStatus.RUNNING, TaskRunStatus.STOPPING)
            )
        );
    }

    public OptionalLong computeDelayMillis(String cronExpression, ZonedDateTime referenceTime) {
        Cron cron = CRON_PARSER.parse(cronExpression);
        ExecutionTime executionTime = ExecutionTime.forCron(cron);
        Optional<ZonedDateTime> nextExecution = executionTime.nextExecution(referenceTime);
        if (nextExecution.isEmpty()) {
            return OptionalLong.empty();
        }
        long delayMillis = java.time.Duration.between(referenceTime, nextExecution.get()).toMillis();
        if (delayMillis < 0) {
            delayMillis = 1000;
        }
        return OptionalLong.of(delayMillis);
    }

    private void seedPlatformConfigs() {
        String tenantId = TenantConstants.SYSTEM_TENANT_ID;
        for (SchedulerConfigItem item : SchedulerConfigItem.values()) {
            tenantContextAccessor.withTenantId(tenantId, (Runnable) () -> {
                boolean exists = platformConfigRepository.existsByTenantIdAndModuleCodeAndConfigCode(
                    tenantId,
                    SchedulerConfigItem.MODULE_CODE,
                    item.getConfigCode()
                );
                if (exists) {
                    return;
                }
                PlatformConfig config = new PlatformConfig();
                config.setModuleCode(SchedulerConfigItem.MODULE_CODE);
                config.setModuleName(SchedulerConfigItem.MODULE_NAME);
                config.setConfigCode(item.getConfigCode());
                config.setConfigName(item.getConfigName());
                config.setConfigValue(item.getDefaultValue());
                config.setDescription(item.getDescription());
                platformConfigRepository.save(config);
            });
        }
    }
}
