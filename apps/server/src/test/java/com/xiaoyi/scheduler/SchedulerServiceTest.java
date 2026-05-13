package com.xiaoyi.scheduler;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.ChunkExecutionMode;
import com.xiaoyi.scheduler.enums.ChunkStrategy;
import com.xiaoyi.scheduler.enums.ScheduleStrategy;
import com.xiaoyi.scheduler.enums.TaskMode;
import com.xiaoyi.scheduler.enums.TaskTriggerType;
import com.xiaoyi.scheduler.repository.ScheduledTaskChunkRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import com.xiaoyi.scheduler.service.ScheduledTaskPlanningService;
import com.xiaoyi.scheduler.spi.ChunkExecutionResult;
import com.xiaoyi.scheduler.spi.PlannedChunk;
import com.xiaoyi.scheduler.spi.ScheduledTaskHandler;
import com.xiaoyi.scheduler.spi.TaskChunkContext;
import com.xiaoyi.scheduler.spi.TaskPlan;
import com.xiaoyi.scheduler.spi.TaskPlanContext;
import com.xiaoyi.scheduler.spi.TaskRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchedulerServiceTest {

    private ScheduledTaskPlanningService planningService;
    private ScheduledTaskRunRepository runRepository;

    @BeforeEach
    void setUp() {
        runRepository = mock(ScheduledTaskRunRepository.class);
        ScheduledTaskChunkRepository chunkRepository = mock(ScheduledTaskChunkRepository.class);
        TaskRegistry taskRegistry = new TaskRegistry(List.of(new TestHandler()));
        TenantContextAccessor tenantContextAccessor = mock(TenantContextAccessor.class);

        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        when(runRepository.save(any(ScheduledTaskRun.class))).thenAnswer(invocation -> {
            ScheduledTaskRun run = invocation.getArgument(0);
            run.setId("run-1");
            return run;
        });
        when(runRepository.update(any(ScheduledTaskRun.class))).thenAnswer(invocation -> invocation.getArgument(0));

        planningService = new ScheduledTaskPlanningService(runRepository, chunkRepository, taskRegistry, tenantContextAccessor);
    }

    @Test
    void createRunAndPlanChunksCreatesRunningRun() {
        ScheduledTaskConfig config = new ScheduledTaskConfig();
        config.setId("cfg-1");
        config.setTenantId("system");
        config.setTaskCode("sync_contacts");
        config.setDefaultParamsJson("{}");

        ScheduledTaskRun run = planningService.createRunAndPlanChunks(config, "{}", TaskTriggerType.MANUAL);
        assertNotNull(run.getId());
        assertEquals("sync_contacts", run.getTaskCode());
        assertEquals(1, run.getTotalChunkCount());
    }

    private static class TestHandler implements ScheduledTaskHandler {

        @Override
        public String getTaskCode() {
            return "sync_contacts";
        }

        @Override
        public String getTaskName() {
            return "Sync Contacts";
        }

        @Override
        public String getDefaultCron() {
            return "0/30 * * * * ?";
        }

        @Override
        public String getDescription() {
            return "Sync contacts task";
        }

        @Override
        public String getModuleName() {
            return "scheduler";
        }

        @Override
        public TaskMode getTaskMode() {
            return TaskMode.SIMPLE;
        }

        @Override
        public ChunkStrategy getChunkStrategy() {
            return ChunkStrategy.SINGLE;
        }

        @Override
        public ChunkExecutionMode getChunkExecutionMode() {
            return ChunkExecutionMode.SEQUENTIAL;
        }

        @Override
        public TaskPlan plan(TaskPlanContext context) {
            PlannedChunk chunk = new PlannedChunk(
                1,
                "single-1",
                context.paramsJson(),
                ScheduleStrategy.IMMEDIATE,
                null,
                LocalDateTime.now(),
                1L
            );
            return new TaskPlan(List.of(chunk), 1L, "PLANNED", "planned");
        }

        @Override
        public ChunkExecutionResult executeChunk(TaskChunkContext context) {
            return ChunkExecutionResult.success(1, 1, 0, 0, "DONE", "ok");
        }
    }
}
