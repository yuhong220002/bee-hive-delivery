package com.xiaoyi.scheduler.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.scheduler.entity.ScheduledTaskChunk;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.TaskChunkStatus;
import com.xiaoyi.scheduler.enums.TaskControlAction;
import com.xiaoyi.scheduler.enums.TaskRunStatus;
import com.xiaoyi.scheduler.enums.TaskTriggerType;
import com.xiaoyi.scheduler.repository.ScheduledTaskChunkRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import com.xiaoyi.scheduler.spi.PlannedChunk;
import com.xiaoyi.scheduler.spi.ScheduledTaskHandler;
import com.xiaoyi.scheduler.spi.TaskPlan;
import com.xiaoyi.scheduler.spi.TaskPlanContext;
import com.xiaoyi.scheduler.spi.TaskRegistry;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Singleton
@RequiredArgsConstructor
public class ScheduledTaskPlanningService {

    private final ScheduledTaskRunRepository runRepository;
    private final ScheduledTaskChunkRepository chunkRepository;
    private final TaskRegistry taskRegistry;
    private final TenantContextAccessor tenantContextAccessor;

    public ScheduledTaskRun createRunAndPlanChunks(ScheduledTaskConfig config, String paramsJson, TaskTriggerType triggerType) {
        String tenantId = config.getTenantId();
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            ScheduledTaskHandler handler = taskRegistry.getHandler(config.getTaskCode())
                .orElseThrow(() -> new IllegalArgumentException("Task handler not found: " + config.getTaskCode()));

            ScheduledTaskRun run = new ScheduledTaskRun();
            run.setTaskConfigId(config.getId());
            run.setTaskCode(config.getTaskCode());
            run.setTriggerType(triggerType);
            run.setStatus(TaskRunStatus.PLANNING);
            run.setParamsJson(paramsJson != null ? paramsJson : config.getDefaultParamsJson());
            run.setControlRequested(TaskControlAction.NONE);
            run.setStartedAt(LocalDateTime.now());
            run.setHeartbeatAt(LocalDateTime.now());
            run = runRepository.save(run);

            TaskPlan plan;
            try {
                plan = handler.plan(new TaskPlanContext(
                    tenantId,
                    run.getId(),
                    config.getTaskCode(),
                    run.getParamsJson(),
                    triggerType,
                    LocalDateTime.now()
                ));
            } catch (Exception ex) {
                run.setStatus(TaskRunStatus.FAILED);
                run.setLastErrorMessage(ex.getMessage());
                run.setEndedAt(LocalDateTime.now());
                return runRepository.update(run);
            }

            List<PlannedChunk> plannedChunks = plan.chunks();
            if (plannedChunks == null || plannedChunks.isEmpty()) {
                plannedChunks = List.of(new PlannedChunk(
                    1,
                    config.getTaskCode() + "-single",
                    run.getParamsJson(),
                    com.xiaoyi.scheduler.enums.ScheduleStrategy.IMMEDIATE,
                    null,
                    LocalDateTime.now(),
                    null
                ));
            }

            for (PlannedChunk plannedChunk : plannedChunks) {
                ScheduledTaskChunk chunk = new ScheduledTaskChunk();
                chunk.setRunId(run.getId());
                chunk.setChunkNo(plannedChunk.chunkNo());
                chunk.setChunkKey(plannedChunk.chunkKey());
                chunk.setStatus(TaskChunkStatus.PENDING);
                chunk.setChunkType(config.getChunkStrategy().name());
                chunk.setParamsJson(plannedChunk.paramsJson());
                chunk.setScheduleStrategy(plannedChunk.scheduleStrategy());
                chunk.setScheduleParamsJson(plannedChunk.scheduleParamsJson());
                chunk.setScheduledAt(plannedChunk.scheduledAt() != null ? plannedChunk.scheduledAt() : LocalDateTime.now());
                chunk.setRecordCount(plannedChunk.recordCount());
                chunkRepository.save(chunk);
            }

            run.setStatus(TaskRunStatus.RUNNING);
            run.setTotalChunkCount(plannedChunks.size());
            run.setPendingChunkCount(plannedChunks.size());
            run.setProgressStage(plan.progressStage());
            run.setProgressMessage(plan.progressMessage());
            run.setTotalRecordCount(plan.totalRecordCount());
            run.setHeartbeatAt(LocalDateTime.now());
            return runRepository.update(run);
        });
    }
}
