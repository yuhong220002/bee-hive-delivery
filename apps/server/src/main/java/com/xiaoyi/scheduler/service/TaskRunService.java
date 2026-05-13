package com.xiaoyi.scheduler.service;

import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.common.util.ValidationUtils;
import com.xiaoyi.platformconfig.service.PlatformConfigService;
import com.xiaoyi.scheduler.entity.ScheduledTaskChunk;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.SchedulerConfigItem;
import com.xiaoyi.scheduler.enums.TaskChunkStatus;
import com.xiaoyi.scheduler.enums.TaskRunStatus;
import com.xiaoyi.scheduler.repository.ScheduledTaskChunkRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.scheduling.annotation.Scheduled;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
public class TaskRunService {

    private final ScheduledTaskRunRepository runRepository;
    private final ScheduledTaskChunkRepository chunkRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final PlatformConfigService platformConfigService;

    public Page<ScheduledTaskRun> listByTaskCode(String tenantId, String taskCode, Integer page, Integer size) {
        Pageable pageable = Pageable.from(
            ValidationUtils.sanitizePage(page),
            ValidationUtils.sanitizeSize(size, 20, 200)
        );
        return tenantContextAccessor.withTenantId(tenantId, () ->
            runRepository.findByTenantIdAndTaskCodeOrderByCreatedTimeDesc(tenantId, taskCode, pageable)
        );
    }

    public Optional<ScheduledTaskRun> getById(String tenantId, String runId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> runRepository.findByIdAndTenantId(runId, tenantId));
    }

    public ScheduledTaskRun recalculateAndUpdate(String tenantId, ScheduledTaskRun run) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            List<ScheduledTaskChunk> chunks = chunkRepository.findByTenantIdAndRunIdOrderByChunkNoAsc(tenantId, run.getId());
            int pending = 0;
            int running = 0;
            int success = 0;
            int failed = 0;
            long processed = 0;
            long successRecords = 0;
            long failedRecords = 0;
            long skippedRecords = 0;

            for (ScheduledTaskChunk chunk : chunks) {
                switch (chunk.getStatus()) {
                    case PENDING -> pending++;
                    case RUNNING -> running++;
                    case SUCCESS -> success++;
                    case FAILED -> failed++;
                    default -> {
                    }
                }
                processed += chunk.getProcessedCount();
                successRecords += chunk.getSuccessCount();
                failedRecords += chunk.getFailedCount();
                skippedRecords += chunk.getSkippedCount();
            }

            run.setTotalChunkCount(chunks.size());
            run.setPendingChunkCount(pending);
            run.setRunningChunkCount(running);
            run.setSuccessChunkCount(success);
            run.setFailedChunkCount(failed);
            run.setProcessedRecordCount(processed);
            run.setSuccessRecordCount(successRecords);
            run.setFailedRecordCount(failedRecords);
            run.setSkippedRecordCount(skippedRecords);

            if (run.getStatus() == TaskRunStatus.STOPPING && running == 0) {
                run.setStatus(TaskRunStatus.STOPPED);
                run.setEndedAt(LocalDateTime.now());
            }

            if ((run.getStatus() == TaskRunStatus.RUNNING || run.getStatus() == TaskRunStatus.STOPPING)
                && pending == 0 && running == 0) {
                run.setEndedAt(LocalDateTime.now());
                run.setStatus(failed > 0 ? TaskRunStatus.FAILED : TaskRunStatus.SUCCESS);
            }

            run.setHeartbeatAt(LocalDateTime.now());
            return runRepository.update(run);
        });
    }

    @Scheduled(fixedDelay = "1m")
    public void markInterruptedRuns() {
        String tenantId = TenantConstants.SYSTEM_TENANT_ID;
        int timeoutMinutes = getRunInterruptTimeoutMinutes();
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(timeoutMinutes);

        tenantContextAccessor.withTenantId(tenantId, () -> {
            List<ScheduledTaskRun> running = runRepository.findByTenantIdAndStatusInOrderByCreatedTimeAsc(
                tenantId,
                List.of(TaskRunStatus.RUNNING, TaskRunStatus.STOPPING)
            );
            for (ScheduledTaskRun run : running) {
                if (run.getHeartbeatAt() == null || run.getHeartbeatAt().isBefore(threshold)) {
                    run.setStatus(TaskRunStatus.INTERRUPTED);
                    run.setEndedAt(LocalDateTime.now());
                    runRepository.update(run);
                }
            }
        });
    }

    @Scheduled(cron = "0 0 0 * * ?")
    public void cleanupHistory() {
        String tenantId = TenantConstants.SYSTEM_TENANT_ID;
        int retentionDays = getHistoryRetentionDays();
        LocalDateTime beforeTime = LocalDateTime.now().minusDays(retentionDays);
        tenantContextAccessor.withTenantId(tenantId, () -> {
            chunkRepository.deleteByTenantIdAndCreatedTimeBefore(tenantId, beforeTime);
            runRepository.deleteByTenantIdAndCreatedTimeBefore(tenantId, beforeTime);
        });
    }

    private int getRunInterruptTimeoutMinutes() {
        String value = platformConfigService.getValueOrDefault(
            TenantConstants.SYSTEM_TENANT_ID,
            SchedulerConfigItem.MODULE_CODE,
            SchedulerConfigItem.RUN_INTERRUPT_TIMEOUT_MINUTES.getConfigCode(),
            SchedulerConfigItem.RUN_INTERRUPT_TIMEOUT_MINUTES.getDefaultValue()
        );
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return SchedulerConfigItem.RUN_INTERRUPT_TIMEOUT_MINUTES.getDefaultValueAsInt();
        }
    }

    private int getHistoryRetentionDays() {
        String value = platformConfigService.getValueOrDefault(
            TenantConstants.SYSTEM_TENANT_ID,
            SchedulerConfigItem.MODULE_CODE,
            SchedulerConfigItem.HISTORY_RETENTION_DAYS.getConfigCode(),
            SchedulerConfigItem.HISTORY_RETENTION_DAYS.getDefaultValue()
        );
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return SchedulerConfigItem.HISTORY_RETENTION_DAYS.getDefaultValueAsInt();
        }
    }
}
