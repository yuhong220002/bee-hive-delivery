package com.xiaoyi.scheduler.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.scheduler.dto.TaskConfigCreateRequest;
import com.xiaoyi.scheduler.dto.TaskConfigUpdateRequest;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.enums.ChunkExecutionMode;
import com.xiaoyi.scheduler.enums.ChunkStrategy;
import com.xiaoyi.scheduler.enums.TaskMode;
import com.xiaoyi.scheduler.repository.ScheduledTaskConfigRepository;
import com.xiaoyi.scheduler.spi.ScheduledTaskHandler;
import com.xiaoyi.scheduler.spi.TaskRegistry;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
public class ScheduledTaskConfigService {

    private final ScheduledTaskConfigRepository configRepository;
    private final TaskRegistry taskRegistry;
    private final TenantContextAccessor tenantContextAccessor;

    public void initDefaultConfigs() {
        List<ScheduledTaskHandler> handlers = taskRegistry.getAllHandlers();
        String tenantId = tenantContextAccessor.getTenantIdOrSystem();
        tenantContextAccessor.withTenantId(tenantId, () -> {
            for (ScheduledTaskHandler handler : handlers) {
                if (configRepository.existsByTenantIdAndTaskCode(tenantId, handler.getTaskCode())) {
                    continue;
                }
                ScheduledTaskConfig config = new ScheduledTaskConfig();
                config.setTaskName(handler.getTaskName());
                config.setTaskCode(handler.getTaskCode());
                config.setDescription(handler.getDescription());
                config.setCronExpression(handler.getDefaultCron());
                config.setDefaultParamsJson(handler.getDefaultParams());
                config.setModuleName(handler.getModuleName());
                config.setEnabled(true);
                config.setTaskMode(handler.getTaskMode());
                config.setChunkStrategy(handler.getChunkStrategy());
                config.setChunkExecutionMode(handler.getChunkExecutionMode());
                config.setMaxChunkConcurrency(handler.getDefaultMaxChunkConcurrency());
                config.setAllowOverlap(false);
                config.setAllowManualTrigger(true);
                configRepository.save(config);
            }
        });
    }

    public ScheduledTaskConfig create(String tenantId, TaskConfigCreateRequest request) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            if (configRepository.existsByTenantIdAndTaskCode(tenantId, request.taskCode())) {
                throw new IllegalArgumentException("Task code already exists: " + request.taskCode());
            }
            ScheduledTaskConfig config = new ScheduledTaskConfig();
            config.setTaskName(request.taskName());
            config.setTaskCode(request.taskCode());
            config.setDescription(request.description());
            config.setCronExpression(request.cronExpression());
            config.setDefaultParamsJson(request.defaultParamsJson());
            config.setEnabled(request.enabled() == null || request.enabled());
            config.setModuleName(request.moduleName());
            config.setTaskMode(parseTaskMode(request.taskMode(), TaskMode.SIMPLE));
            config.setChunkStrategy(parseChunkStrategy(request.chunkStrategy(), ChunkStrategy.SINGLE));
            config.setChunkExecutionMode(parseChunkExecutionMode(request.chunkExecutionMode(), ChunkExecutionMode.SEQUENTIAL));
            config.setMaxChunkConcurrency(normalizeConcurrency(request.maxChunkConcurrency()));
            config.setAllowOverlap(Boolean.TRUE.equals(request.allowOverlap()));
            config.setAllowManualTrigger(request.allowManualTrigger() == null || request.allowManualTrigger());
            return configRepository.save(config);
        });
    }

    public Optional<ScheduledTaskConfig> update(String tenantId, String taskCode, TaskConfigUpdateRequest request) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            Optional<ScheduledTaskConfig> configOpt = configRepository.findByTenantIdAndTaskCode(tenantId, taskCode);
            if (configOpt.isEmpty()) {
                return Optional.empty();
            }
            ScheduledTaskConfig config = configOpt.get();
            if (request.taskName() != null) {
                config.setTaskName(request.taskName());
            }
            if (request.description() != null) {
                config.setDescription(request.description());
            }
            if (request.cronExpression() != null) {
                config.setCronExpression(request.cronExpression());
            }
            if (request.defaultParamsJson() != null) {
                config.setDefaultParamsJson(request.defaultParamsJson());
            }
            if (request.enabled() != null) {
                config.setEnabled(request.enabled());
            }
            if (request.moduleName() != null) {
                config.setModuleName(request.moduleName());
            }
            if (request.taskMode() != null) {
                config.setTaskMode(parseTaskMode(request.taskMode(), config.getTaskMode()));
            }
            if (request.chunkStrategy() != null) {
                config.setChunkStrategy(parseChunkStrategy(request.chunkStrategy(), config.getChunkStrategy()));
            }
            if (request.chunkExecutionMode() != null) {
                config.setChunkExecutionMode(parseChunkExecutionMode(request.chunkExecutionMode(), config.getChunkExecutionMode()));
            }
            if (request.maxChunkConcurrency() != null) {
                config.setMaxChunkConcurrency(normalizeConcurrency(request.maxChunkConcurrency()));
            }
            if (request.allowOverlap() != null) {
                config.setAllowOverlap(request.allowOverlap());
            }
            if (request.allowManualTrigger() != null) {
                config.setAllowManualTrigger(request.allowManualTrigger());
            }
            return Optional.of(configRepository.update(config));
        });
    }

    public List<ScheduledTaskConfig> listByTenant(String tenantId, Boolean enabled) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            if (enabled == null) {
                return configRepository.findByTenantId(tenantId);
            }
            return configRepository.findByTenantIdAndEnabledOrderByTaskCodeAsc(tenantId, enabled);
        });
    }

    public Optional<ScheduledTaskConfig> getByTaskCode(String tenantId, String taskCode) {
        return tenantContextAccessor.withTenantId(tenantId, () -> configRepository.findByTenantIdAndTaskCode(tenantId, taskCode));
    }

    public List<ScheduledTaskConfig> listEnabled(String tenantId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> configRepository.findByTenantIdAndEnabledOrderByTaskCodeAsc(tenantId, true));
    }

    private int normalizeConcurrency(Integer value) {
        if (value == null || value < 1) {
            return 1;
        }
        return value;
    }

    private TaskMode parseTaskMode(String value, TaskMode fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return TaskMode.valueOf(value.toUpperCase(Locale.ROOT));
    }

    private ChunkStrategy parseChunkStrategy(String value, ChunkStrategy fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return ChunkStrategy.valueOf(value.toUpperCase(Locale.ROOT));
    }

    private ChunkExecutionMode parseChunkExecutionMode(String value, ChunkExecutionMode fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return ChunkExecutionMode.valueOf(value.toUpperCase(Locale.ROOT));
    }
}
