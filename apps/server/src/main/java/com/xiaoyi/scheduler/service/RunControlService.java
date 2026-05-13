package com.xiaoyi.scheduler.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.scheduler.entity.ScheduledTaskChunk;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.TaskChunkStatus;
import com.xiaoyi.scheduler.enums.TaskControlAction;
import com.xiaoyi.scheduler.enums.TaskRunStatus;
import com.xiaoyi.scheduler.repository.ScheduledTaskChunkRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
public class RunControlService {

    private final ScheduledTaskRunRepository runRepository;
    private final ScheduledTaskChunkRepository chunkRepository;
    private final TaskRunService taskRunService;
    private final TenantContextAccessor tenantContextAccessor;

    public Optional<ScheduledTaskRun> stop(String tenantId, String runId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            Optional<ScheduledTaskRun> runOpt = runRepository.findByIdAndTenantId(runId, tenantId);
            if (runOpt.isEmpty()) {
                return Optional.empty();
            }
            ScheduledTaskRun run = runOpt.get();
            run.setControlRequested(TaskControlAction.STOP);
            run.setStatus(run.getRunningChunkCount() > 0 ? TaskRunStatus.STOPPING : TaskRunStatus.STOPPED);
            if (run.getStatus() == TaskRunStatus.STOPPED) {
                run.setEndedAt(LocalDateTime.now());
            }
            return Optional.of(runRepository.update(run));
        });
    }

    public Optional<ScheduledTaskRun> continueRun(String tenantId, String runId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            Optional<ScheduledTaskRun> runOpt = runRepository.findByIdAndTenantId(runId, tenantId);
            if (runOpt.isEmpty()) {
                return Optional.empty();
            }
            ScheduledTaskRun run = runOpt.get();
            run.setControlRequested(TaskControlAction.CONTINUE);
            run.setStatus(TaskRunStatus.RUNNING);
            run.setEndedAt(null);
            run.setHeartbeatAt(LocalDateTime.now());
            ScheduledTaskRun updated = runRepository.update(run);
            return Optional.of(taskRunService.recalculateAndUpdate(tenantId, updated));
        });
    }

    public Optional<ScheduledTaskRun> rerunFailed(String tenantId, String runId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            Optional<ScheduledTaskRun> runOpt = runRepository.findByIdAndTenantId(runId, tenantId);
            if (runOpt.isEmpty()) {
                return Optional.empty();
            }
            ScheduledTaskRun run = runOpt.get();
            List<ScheduledTaskChunk> failedChunks = chunkRepository.findByTenantIdAndRunIdAndStatusOrderByChunkNoAsc(
                tenantId,
                runId,
                TaskChunkStatus.FAILED
            );
            for (ScheduledTaskChunk chunk : failedChunks) {
                chunk.setStatus(TaskChunkStatus.PENDING);
                chunk.setRetryCount(chunk.getRetryCount() + 1);
                chunk.setErrorMessage(null);
                chunk.setStartedAt(null);
                chunk.setEndedAt(null);
                chunkRepository.update(chunk);
            }
            run.setControlRequested(TaskControlAction.RERUN_FAILED);
            run.setStatus(TaskRunStatus.RUNNING);
            run.setEndedAt(null);
            run.setHeartbeatAt(LocalDateTime.now());
            ScheduledTaskRun updated = runRepository.update(run);
            return Optional.of(taskRunService.recalculateAndUpdate(tenantId, updated));
        });
    }
}
