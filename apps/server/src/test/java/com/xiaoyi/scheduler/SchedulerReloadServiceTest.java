package com.xiaoyi.scheduler;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.scheduler.entity.ScheduledTaskChunk;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.TaskChunkStatus;
import com.xiaoyi.scheduler.enums.TaskRunStatus;
import com.xiaoyi.scheduler.repository.ScheduledTaskChunkRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import com.xiaoyi.scheduler.service.RunControlService;
import com.xiaoyi.scheduler.service.TaskRunService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchedulerReloadServiceTest {

    private RunControlService controlService;
    private ScheduledTaskRunRepository runRepository;
    private ScheduledTaskChunkRepository chunkRepository;

    @BeforeEach
    void setUp() {
        runRepository = mock(ScheduledTaskRunRepository.class);
        chunkRepository = mock(ScheduledTaskChunkRepository.class);
        TaskRunService taskRunService = mock(TaskRunService.class);
        TenantContextAccessor tenantContextAccessor = mock(TenantContextAccessor.class);

        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        when(runRepository.update(any(ScheduledTaskRun.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(chunkRepository.update(any(ScheduledTaskChunk.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(taskRunService.recalculateAndUpdate(anyString(), any(ScheduledTaskRun.class)))
            .thenAnswer(invocation -> invocation.getArgument(1));

        controlService = new RunControlService(runRepository, chunkRepository, taskRunService, tenantContextAccessor);
    }

    @Test
    void stopMarksRunStoppingWhenChunksRunning() {
        ScheduledTaskRun run = new ScheduledTaskRun();
        run.setId("run-1");
        run.setRunningChunkCount(1);
        run.setStatus(TaskRunStatus.RUNNING);
        when(runRepository.findByIdAndTenantId("run-1", "system")).thenReturn(Optional.of(run));

        ScheduledTaskRun stopped = controlService.stop("system", "run-1").orElseThrow();
        assertEquals(TaskRunStatus.STOPPING, stopped.getStatus());
    }

    @Test
    void rerunFailedResetsFailedChunksToPending() {
        ScheduledTaskRun run = new ScheduledTaskRun();
        run.setId("run-1");
        run.setStatus(TaskRunStatus.FAILED);
        when(runRepository.findByIdAndTenantId("run-1", "system")).thenReturn(Optional.of(run));

        ScheduledTaskChunk failed = new ScheduledTaskChunk();
        failed.setStatus(TaskChunkStatus.FAILED);
        failed.setRetryCount(0);
        when(chunkRepository.findByTenantIdAndRunIdAndStatusOrderByChunkNoAsc("system", "run-1", TaskChunkStatus.FAILED))
            .thenReturn(List.of(failed));

        ScheduledTaskRun rerun = controlService.rerunFailed("system", "run-1").orElseThrow();
        assertEquals(TaskRunStatus.RUNNING, rerun.getStatus());
    }
}
