package com.xiaoyi.scheduler.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.scheduler.entity.ScheduledTaskChunk;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.SchedulerConfigItem;
import com.xiaoyi.scheduler.enums.TaskChunkStatus;
import com.xiaoyi.scheduler.enums.TaskControlAction;
import com.xiaoyi.scheduler.enums.TaskRunStatus;
import com.xiaoyi.scheduler.repository.ScheduledTaskChunkRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskConfigRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import com.xiaoyi.scheduler.spi.ChunkExecutionResult;
import com.xiaoyi.scheduler.spi.ScheduledTaskHandler;
import com.xiaoyi.scheduler.spi.TaskChunkContext;
import com.xiaoyi.scheduler.spi.TaskRegistry;
import com.xiaoyi.platformconfig.service.PlatformConfigService;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class TaskDispatcherService {

    private final ScheduledTaskRunRepository runRepository;
    private final ScheduledTaskChunkRepository chunkRepository;
    private final ScheduledTaskConfigRepository configRepository;
    private final TaskRegistry taskRegistry;
    private final TaskRunService taskRunService;
    private final TenantContextAccessor tenantContextAccessor;
    private final PlatformConfigService platformConfigService;

    public void dispatchDueChunks(String tenantId) {
        tenantContextAccessor.withTenantId(tenantId, () -> {
            List<ScheduledTaskRun> runs = runRepository.findByTenantIdAndStatusInOrderByCreatedTimeAsc(
                tenantId,
                List.of(TaskRunStatus.RUNNING, TaskRunStatus.STOPPING)
            );
            int globalLimit = getGlobalChunkConcurrency(tenantId);
            int globalRunning = (int) chunkRepository.countByTenantIdAndStatus(tenantId, TaskChunkStatus.RUNNING);
            int globalRemaining = Math.max(globalLimit - globalRunning, 0);

            for (ScheduledTaskRun run : runs) {
                if (globalRemaining <= 0) {
                    break;
                }
                if (run.getControlRequested() == TaskControlAction.STOP) {
                    run.setStatus(run.getRunningChunkCount() > 0 ? TaskRunStatus.STOPPING : TaskRunStatus.STOPPED);
                    runRepository.update(run);
                    continue;
                }

                ScheduledTaskConfig config = configRepository.findByTenantIdAndTaskCode(tenantId, run.getTaskCode()).orElse(null);
                if (config == null) {
                    run.setStatus(TaskRunStatus.FAILED);
                    run.setLastErrorMessage("Task config not found");
                    run.setEndedAt(LocalDateTime.now());
                    runRepository.update(run);
                    continue;
                }

                int runRemaining = Math.max(config.getMaxChunkConcurrency() - run.getRunningChunkCount(), 0);
                int dispatchLimit = Math.min(globalRemaining, runRemaining);
                if (dispatchLimit <= 0) {
                    continue;
                }

                List<ScheduledTaskChunk> dueChunks = chunkRepository.findByTenantIdAndRunIdAndStatusAndScheduledAtLessThanEqualsOrderByChunkNoAsc(
                    tenantId,
                    run.getId(),
                    TaskChunkStatus.PENDING,
                    LocalDateTime.now()
                );
                int dispatched = 0;
                for (ScheduledTaskChunk chunk : dueChunks) {
                    if (dispatched >= dispatchLimit) {
                        break;
                    }
                    executeChunk(tenantId, config, run, chunk);
                    dispatched++;
                    globalRemaining--;
                }
            }
        });
    }

    private void executeChunk(String tenantId, ScheduledTaskConfig config, ScheduledTaskRun run, ScheduledTaskChunk chunk) {
        Optional<ScheduledTaskHandler> handlerOpt = taskRegistry.getHandler(config.getTaskCode());
        if (handlerOpt.isEmpty()) {
            chunk.setStatus(TaskChunkStatus.FAILED);
            chunk.setErrorMessage("Task handler not found");
            chunk.setEndedAt(LocalDateTime.now());
            chunkRepository.update(chunk);
            run.setLastErrorMessage("Task handler not found");
            runRepository.update(run);
            taskRunService.recalculateAndUpdate(tenantId, run);
            return;
        }

        chunk.setStatus(TaskChunkStatus.RUNNING);
        chunk.setStartedAt(LocalDateTime.now());
        chunk.setHeartbeatAt(LocalDateTime.now());
        chunkRepository.update(chunk);

        try {
            ChunkExecutionResult result = handlerOpt.get().executeChunk(new TaskChunkContext(
                tenantId,
                run.getId(),
                chunk.getId(),
                chunk.getChunkNo(),
                chunk.getParamsJson(),
                chunk.getRetryCount()
            ));
            chunk.setProcessedCount(result.processedCount());
            chunk.setSuccessCount(result.successCount());
            chunk.setFailedCount(result.failedCount());
            chunk.setSkippedCount(result.skippedCount());
            chunk.setErrorMessage(result.errorMessage());
            chunk.setStatus(result.errorMessage() == null ? TaskChunkStatus.SUCCESS : TaskChunkStatus.FAILED);
            chunk.setEndedAt(LocalDateTime.now());
            chunk.setHeartbeatAt(LocalDateTime.now());
            chunkRepository.update(chunk);

            run.setProgressStage(result.progressStage());
            run.setProgressMessage(result.progressMessage());
            run.setHeartbeatAt(LocalDateTime.now());
            runRepository.update(run);
        } catch (Exception ex) {
            log.error("Chunk execution failed runId={} chunkNo={} error={}", run.getId(), chunk.getChunkNo(), ex.getMessage());
            chunk.setStatus(TaskChunkStatus.FAILED);
            chunk.setErrorMessage(ex.getMessage());
            chunk.setEndedAt(LocalDateTime.now());
            chunk.setHeartbeatAt(LocalDateTime.now());
            chunkRepository.update(chunk);
            run.setLastErrorMessage(ex.getMessage());
            run.setHeartbeatAt(LocalDateTime.now());
            runRepository.update(run);
        }

        taskRunService.recalculateAndUpdate(tenantId, run);
    }

    private int getGlobalChunkConcurrency(String tenantId) {
        String value = platformConfigService.getValueOrDefault(
            tenantId,
            SchedulerConfigItem.MODULE_CODE,
            SchedulerConfigItem.MAX_GLOBAL_CHUNK_CONCURRENCY.getConfigCode(),
            SchedulerConfigItem.MAX_GLOBAL_CHUNK_CONCURRENCY.getDefaultValue()
        );
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return SchedulerConfigItem.MAX_GLOBAL_CHUNK_CONCURRENCY.getDefaultValueAsInt();
        }
    }
}
