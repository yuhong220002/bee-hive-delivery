package com.xiaoyi.platformconfig;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.platformconfig.dto.PlatformConfigCreateRequest;
import com.xiaoyi.platformconfig.dto.PlatformConfigUpdateRequest;
import com.xiaoyi.platformconfig.entity.PlatformConfig;
import com.xiaoyi.platformconfig.exception.PlatformConfigConflictException;
import com.xiaoyi.platformconfig.exception.PlatformConfigNotFoundException;
import com.xiaoyi.platformconfig.repository.PlatformConfigRepository;
import com.xiaoyi.platformconfig.service.PlatformConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PlatformConfigServiceTest {

    @Mock
    private PlatformConfigRepository configRepository;

    @Mock
    private TenantContextAccessor tenantContextAccessor;

    private PlatformConfigService configService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                @SuppressWarnings("unchecked")
                Supplier<Object> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        configService = new PlatformConfigService(configRepository, tenantContextAccessor);
    }

    @Test
    void create_shouldCreateSuccessfully() {
        when(configRepository.existsByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(false);
        when(configRepository.save(any(PlatformConfig.class))).thenAnswer(i -> {
            PlatformConfig config = i.getArgument(0);
            config.setId("test-id");
            return config;
        });

        PlatformConfig result = configService.create(
            "tenant-a",
            new PlatformConfigCreateRequest(
                "scheduler",
                "Task Scheduler",
                "max_tasks",
                "Max Tasks",
                "20",
                "Maximum concurrent tasks"
            )
        );

        assertNotNull(result);
        assertEquals("scheduler", result.getModuleCode());
        assertEquals("max_tasks", result.getConfigCode());
        assertEquals("20", result.getConfigValue());
    }

    @Test
    void create_shouldThrowWhenDuplicate() {
        when(configRepository.existsByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(true);

        assertThrows(
            PlatformConfigConflictException.class,
            () -> configService.create(
                "tenant-a",
                new PlatformConfigCreateRequest(
                    "scheduler",
                    "Task Scheduler",
                    "max_tasks",
                    "Max Tasks",
                    "20",
                    null
                )
            )
        );
    }

    @Test
    void get_shouldReturnConfig() {
        PlatformConfig config = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.of(config));

        Optional<PlatformConfig> result = configService.get("tenant-a", "scheduler", "max_tasks");

        assertTrue(result.isPresent());
        assertEquals("max_tasks", result.get().getConfigCode());
    }

    @Test
    void get_shouldReturnEmptyWhenNotFound() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "unknown"))
            .thenReturn(Optional.empty());

        Optional<PlatformConfig> result = configService.get("tenant-a", "scheduler", "unknown");

        assertTrue(result.isEmpty());
    }

    @Test
    void listByModule_shouldReturnConfigs() {
        PlatformConfig config1 = createTestConfig();
        PlatformConfig config2 = createTestConfig();
        config2.setConfigCode("min_tasks");

        when(configRepository.findByTenantIdAndModuleCode("tenant-a", "scheduler"))
            .thenReturn(List.of(config1, config2));

        List<PlatformConfig> result = configService.listByModule("tenant-a", "scheduler");

        assertEquals(2, result.size());
    }

    @Test
    void update_shouldUpdateSuccessfully() {
        PlatformConfig existing = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.of(existing));
        when(configRepository.update(any(PlatformConfig.class))).thenAnswer(i -> i.getArgument(0));

        PlatformConfig result = configService.update(
            "tenant-a",
            "scheduler",
            "max_tasks",
            new PlatformConfigUpdateRequest("New Name", "50", "Updated description")
        );

        assertEquals("New Name", result.getConfigName());
        assertEquals("50", result.getConfigValue());
        assertEquals("Updated description", result.getDescription());
    }

    @Test
    void update_shouldThrowWhenNotFound() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "unknown"))
            .thenReturn(Optional.empty());

        assertThrows(
            PlatformConfigNotFoundException.class,
            () -> configService.update(
                "tenant-a",
                "scheduler",
                "unknown",
                new PlatformConfigUpdateRequest("Name", "value", null)
            )
        );
    }

    @Test
    void delete_shouldDeleteSuccessfully() {
        PlatformConfig config = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.of(config));

        assertDoesNotThrow(() -> configService.delete("tenant-a", "scheduler", "max_tasks"));
        verify(configRepository).delete(config);
    }

    @Test
    void delete_shouldThrowWhenNotFound() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "unknown"))
            .thenReturn(Optional.empty());

        assertThrows(
            PlatformConfigNotFoundException.class,
            () -> configService.delete("tenant-a", "scheduler", "unknown")
        );
    }

    @Test
    void getValue_shouldReturnValue() {
        PlatformConfig config = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.of(config));

        String result = configService.getValue("tenant-a", "scheduler", "max_tasks");

        assertEquals("20", result);
    }

    @Test
    void getValue_shouldThrowWhenNotFound() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "unknown"))
            .thenReturn(Optional.empty());

        assertThrows(
            PlatformConfigNotFoundException.class,
            () -> configService.getValue("tenant-a", "scheduler", "unknown")
        );
    }

    @Test
    void getValueOrDefault_shouldReturnValueWhenExists() {
        PlatformConfig config = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.of(config));

        String result = configService.getValueOrDefault("tenant-a", "scheduler", "max_tasks", "10");

        assertEquals("20", result);
    }

    @Test
    void getValueOrDefault_shouldReturnDefaultWhenNotExists() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "unknown"))
            .thenReturn(Optional.empty());

        String result = configService.getValueOrDefault("tenant-a", "scheduler", "unknown", "10");

        assertEquals("10", result);
    }

    @Test
    void setValue_shouldUpdateValue() {
        PlatformConfig config = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.of(config));
        when(configRepository.update(any(PlatformConfig.class))).thenAnswer(i -> i.getArgument(0));

        assertDoesNotThrow(() -> configService.setValue("tenant-a", "scheduler", "max_tasks", "50"));
        verify(configRepository).update(config);
    }

    @Test
    void setValue_shouldThrowWhenNotFound() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "unknown"))
            .thenReturn(Optional.empty());

        assertThrows(
            PlatformConfigNotFoundException.class,
            () -> configService.setValue("tenant-a", "scheduler", "unknown", "50")
        );
    }

    @Test
    void upsert_shouldCreateWhenNotExists() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.empty());
        when(configRepository.save(any(PlatformConfig.class))).thenAnswer(i -> {
            PlatformConfig config = i.getArgument(0);
            config.setId("new-id");
            return config;
        });

        PlatformConfig result = configService.upsert(
            "tenant-a", "scheduler", "Task Scheduler",
            "max_tasks", "Max Tasks", "20"
        );

        assertNotNull(result);
        assertEquals("20", result.getConfigValue());
        verify(configRepository).save(any(PlatformConfig.class));
        verify(configRepository, never()).update(any());
    }

    @Test
    void upsert_shouldUpdateWhenExists() {
        PlatformConfig existing = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.of(existing));
        when(configRepository.update(any(PlatformConfig.class))).thenAnswer(i -> i.getArgument(0));

        PlatformConfig result = configService.upsert(
            "tenant-a", "scheduler", "Task Scheduler",
            "max_tasks", "New Name", "50"
        );

        assertEquals("50", result.getConfigValue());
        assertEquals("New Name", result.getConfigName());
        verify(configRepository).update(existing);
        verify(configRepository, never()).save(any());
    }

    @Test
    void getModuleConfigs_shouldCallListByModule() {
        PlatformConfig config = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCode("tenant-a", "scheduler"))
            .thenReturn(List.of(config));

        List<PlatformConfig> result = configService.getModuleConfigs("tenant-a", "scheduler");

        assertEquals(1, result.size());
    }

    @Test
    void crossTenantIsolation_differentTenantShouldNotAccessOtherTenantConfig() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-b", "scheduler", "max_tasks"))
            .thenReturn(Optional.empty());

        Optional<PlatformConfig> result = configService.get("tenant-b", "scheduler", "max_tasks");

        assertTrue(result.isEmpty());
        verify(configRepository).findByTenantIdAndModuleCodeAndConfigCode("tenant-b", "scheduler", "max_tasks");
    }

    @Test
    void upsert_shouldHandleNullDescription() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.empty());
        when(configRepository.save(any(PlatformConfig.class))).thenAnswer(i -> {
            PlatformConfig config = i.getArgument(0);
            config.setId("new-id");
            return config;
        });

        PlatformConfig result = configService.upsert(
            "tenant-a", "scheduler", "Task Scheduler",
            "max_tasks", "Max Tasks", "20", null
        );

        assertNotNull(result);
        assertNull(result.getDescription());
    }

    @Test
    void upsertWithDescription_shouldCreateWhenNotExists() {
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.empty());
        when(configRepository.save(any(PlatformConfig.class))).thenAnswer(i -> {
            PlatformConfig config = i.getArgument(0);
            config.setId("new-id");
            return config;
        });

        PlatformConfig result = configService.upsert(
            "tenant-a", "scheduler", "Task Scheduler",
            "max_tasks", "Max Tasks", "20", "Test description"
        );

        assertNotNull(result);
        assertEquals("Test description", result.getDescription());
    }

    @Test
    void update_shouldHandleNullFields() {
        PlatformConfig existing = createTestConfig();
        when(configRepository.findByTenantIdAndModuleCodeAndConfigCode("tenant-a", "scheduler", "max_tasks"))
            .thenReturn(Optional.of(existing));
        when(configRepository.update(any(PlatformConfig.class))).thenAnswer(i -> i.getArgument(0));

        PlatformConfig result = configService.update(
            "tenant-a",
            "scheduler",
            "max_tasks",
            new PlatformConfigUpdateRequest(null, null, null)
        );

        assertEquals("Max Tasks", result.getConfigName());
        assertEquals("20", result.getConfigValue());
        assertEquals("Maximum concurrent tasks", result.getDescription());
    }

    private PlatformConfig createTestConfig() {
        PlatformConfig config = new PlatformConfig();
        config.setId("test-id");
        config.setModuleCode("scheduler");
        config.setModuleName("Task Scheduler");
        config.setConfigCode("max_tasks");
        config.setConfigName("Max Tasks");
        config.setConfigValue("20");
        config.setDescription("Maximum concurrent tasks");
        return config;
    }
}
