package com.xiaoyi.scheduler;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.platformconfig.repository.PlatformConfigRepository;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.repository.ScheduledTaskConfigRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import com.xiaoyi.scheduler.service.DatabaseTaskScheduler;
import com.xiaoyi.scheduler.service.ScheduledTaskConfigService;
import com.xiaoyi.scheduler.service.ScheduledTaskPlanningService;
import com.xiaoyi.scheduler.service.TaskDispatcherService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseTaskSchedulerTest {

    private ScheduledTaskConfigRepository configRepository;
    private ScheduledTaskRunRepository runRepository;
    private ScheduledTaskPlanningService planningService;
    private DatabaseTaskScheduler scheduler;

    @BeforeEach
    void setUp() {
        PlatformConfigRepository platformConfigRepository = mock(PlatformConfigRepository.class);
        ScheduledTaskConfigService configService = mock(ScheduledTaskConfigService.class);
        configRepository = mock(ScheduledTaskConfigRepository.class);
        runRepository = mock(ScheduledTaskRunRepository.class);
        planningService = mock(ScheduledTaskPlanningService.class);
        TaskDispatcherService dispatcherService = mock(TaskDispatcherService.class);
        TenantContextAccessor tenantContextAccessor = mock(TenantContextAccessor.class);

        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        when(platformConfigRepository.existsByTenantIdAndModuleCodeAndConfigCode(anyString(), anyString(), anyString()))
            .thenReturn(true);

        scheduler = new DatabaseTaskScheduler(
            platformConfigRepository,
            configService,
            configRepository,
            runRepository,
            planningService,
            dispatcherService,
            tenantContextAccessor
        );
    }

    @Test
    void computeDelayMillisReturnsPositiveDelay() {
        OptionalLong delay = scheduler.computeDelayMillis("0/30 * * * * ?", ZonedDateTime.now());
        assertTrue(delay.isPresent());
        assertTrue(delay.getAsLong() >= 0);
    }

    @Test
    void triggerTaskRejectsManualTriggerDisabled() {
        ScheduledTaskConfig config = new ScheduledTaskConfig();
        config.setTaskCode("sync_contacts");
        config.setAllowManualTrigger(false);

        when(configRepository.findByTenantIdAndTaskCode("system", "sync_contacts")).thenReturn(Optional.of(config));

        assertThrows(IllegalArgumentException.class, () -> scheduler.triggerTask("sync_contacts", "system"));
    }

    @Test
    void triggerTaskCreatesRunWhenManualTriggerAllowed() {
        ScheduledTaskConfig config = new ScheduledTaskConfig();
        config.setId("cfg-1");
        config.setTaskCode("sync_contacts");
        config.setAllowManualTrigger(true);
        config.setDefaultParamsJson("{}");

        ScheduledTaskRun run = new ScheduledTaskRun();
        run.setId("run-1");

        when(configRepository.findByTenantIdAndTaskCode("system", "sync_contacts")).thenReturn(Optional.of(config));
        when(planningService.createRunAndPlanChunks(any(ScheduledTaskConfig.class), anyString(), any()))
            .thenReturn(run);

        ScheduledTaskRun result = scheduler.triggerTask("sync_contacts", "system");
        assertTrue("run-1".equals(result.getId()));
    }
}
