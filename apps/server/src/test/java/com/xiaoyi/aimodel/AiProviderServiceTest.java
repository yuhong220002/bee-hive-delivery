package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.AiProviderCreateRequest;
import com.xiaoyi.aimodel.dto.AiProviderUpdateRequest;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiMetadataSource;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiProviderConflictException;
import com.xiaoyi.aimodel.repository.AiProviderRepository;
import com.xiaoyi.aimodel.service.AiConfigChangedEvent;
import com.xiaoyi.aimodel.service.AiProviderService;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.event.ApplicationEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class AiProviderServiceTest {

    @Mock
    private AiProviderRepository providerRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    @Mock
    private AuditService auditService;

    private AiProviderService providerService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                @SuppressWarnings("unchecked")
                Supplier<Object> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        providerService = new AiProviderService(providerRepository, tenantContextAccessor, eventPublisher, auditService);
    }

    @Test
    void create_shouldThrowWhenNonSystemTenant() {
        assertThrows(AiPermissionDeniedException.class, () -> providerService.create("tenant-a",
            new AiProviderCreateRequest("openai", AiProviderType.OPENAI_COMPATIBLE, null, null, null, null)));
    }

    @Test
    void create_shouldThrowWhenDuplicate() {
        when(providerRepository.existsByProviderCodeAndTenantId("openai", "system")).thenReturn(true);
        assertThrows(AiProviderConflictException.class, () -> providerService.create("system",
            new AiProviderCreateRequest("openai", AiProviderType.OPENAI_COMPATIBLE, null, null, null, null)));
    }

    @Test
    void create_shouldSucceed() {
        when(providerRepository.existsByProviderCodeAndTenantId("openai", "system")).thenReturn(false);
        when(providerRepository.save(any(AiProvider.class))).thenAnswer(i -> i.getArgument(0));
        AiProvider provider = providerService.create("system",
            new AiProviderCreateRequest("openai", AiProviderType.OPENAI_COMPATIBLE, null, null, null, null));
        assertNotNull(provider);
        assertEquals(10, provider.getTimeoutSeconds());
        assertEquals(AiMetadataSource.MANUAL, provider.getSource());
    }

    @Test
    void update_shouldPreserveExistingSource() {
        AiProvider existing = new AiProvider();
        existing.setProviderCode("openai");
        existing.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        existing.setDescription("before");
        existing.setSource(AiMetadataSource.MODELS_DEV);

        when(providerRepository.findByProviderCodeAndTenantId("openai", "system")).thenReturn(Optional.of(existing));
        when(providerRepository.update(any(AiProvider.class))).thenAnswer(i -> i.getArgument(0));

        AiProvider updated = providerService.update(
            "system",
            "openai",
            new AiProviderUpdateRequest(null, null, null, null, "after")
        );

        assertEquals("after", updated.getDescription());
        assertEquals(AiMetadataSource.MODELS_DEV, updated.getSource());
    }

    @Test
    void updateStatus_shouldPreserveExistingSource() {
        AiProvider existing = new AiProvider();
        existing.setProviderCode("openai");
        existing.setStatus(AiConfigStatus.ENABLED);
        existing.setSource(AiMetadataSource.MANUAL);

        when(providerRepository.findByProviderCodeAndTenantId("openai", "system")).thenReturn(Optional.of(existing));
        when(providerRepository.update(any(AiProvider.class))).thenAnswer(i -> i.getArgument(0));

        AiProvider updated = providerService.updateStatus("system", "openai", AiConfigStatus.DISABLED);

        assertEquals(AiConfigStatus.DISABLED, updated.getStatus());
        assertEquals(AiMetadataSource.MANUAL, updated.getSource());
    }
}
