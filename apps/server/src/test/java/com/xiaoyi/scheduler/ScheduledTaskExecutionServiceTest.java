package com.xiaoyi.scheduler;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.platformconfig.service.PlatformConfigService;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.SchedulerConfigItem;
import com.xiaoyi.scheduler.repository.ScheduledTaskChunkRepository;
import com.xiaoyi.scheduler.repository.ScheduledTaskRunRepository;
import com.xiaoyi.scheduler.service.TaskRunService;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScheduledTaskExecutionServiceTest {

    private TaskRunService runService;
    private ScheduledTaskRunRepository runRepository;

    @BeforeEach
    void setUp() {
        runRepository = mock(ScheduledTaskRunRepository.class);
        ScheduledTaskChunkRepository chunkRepository = mock(ScheduledTaskChunkRepository.class);
        TenantContextAccessor tenantContextAccessor = mock(TenantContextAccessor.class);
        PlatformConfigService platformConfigService = mock(PlatformConfigService.class);

        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        when(platformConfigService.getValueOrDefault(anyString(), anyString(), anyString(), anyString()))
            .thenReturn(SchedulerConfigItem.RUN_INTERRUPT_TIMEOUT_MINUTES.getDefaultValue());

        runService = new TaskRunService(runRepository, chunkRepository, tenantContextAccessor, platformConfigService);
    }

    @Test
    void listByTaskCodeReturnsPagedRuns() {
        ScheduledTaskRun run = new ScheduledTaskRun();
        run.setTaskCode("sync_contacts");

        when(runRepository.findByTenantIdAndTaskCodeOrderByCreatedTimeDesc(anyString(), anyString(), any(Pageable.class)))
            .thenReturn(Page.of(List.of(run), Pageable.from(0, 20), 1L));

        Page<ScheduledTaskRun> page = runService.listByTaskCode("system", "sync_contacts", 0, 20);
        assertEquals(1, page.getTotalSize());
        assertEquals("sync_contacts", page.getContent().getFirst().getTaskCode());
    }
}
