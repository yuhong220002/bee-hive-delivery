package com.xiaoyi.scheduler;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.repository.ScheduledTaskConfigRepository;
import com.xiaoyi.scheduler.service.ScheduledTaskConfigService;
import com.xiaoyi.scheduler.spi.TaskRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScheduledTaskIsolationTest {

    private ScheduledTaskConfigService configService;

    @BeforeEach
    void setUp() {
        ScheduledTaskConfigRepository configRepository = mock(ScheduledTaskConfigRepository.class);
        TaskRegistry taskRegistry = new TaskRegistry(List.of());
        TenantContextAccessor tenantContextAccessor = mock(TenantContextAccessor.class);

        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });

        ScheduledTaskConfig cfg = new ScheduledTaskConfig();
        cfg.setTenantId("tenant-a");
        cfg.setTaskCode("t1");
        when(configRepository.findByTenantIdAndEnabledOrderByTaskCodeAsc("tenant-a", true))
            .thenReturn(List.of(cfg));

        configService = new ScheduledTaskConfigService(configRepository, taskRegistry, tenantContextAccessor);
    }

    @Test
    void listByTenantUsesTenantFilterPath() {
        List<ScheduledTaskConfig> configs = configService.listByTenant("tenant-a", true);
        assertEquals(1, configs.size());
        assertEquals("t1", configs.getFirst().getTaskCode());
    }
}
