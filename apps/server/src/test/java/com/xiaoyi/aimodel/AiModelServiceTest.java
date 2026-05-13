package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.AiModelCreateRequest;
import com.xiaoyi.aimodel.dto.AiModelUpdateRequest;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiMetadataSource;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.repository.AiModelRepository;
import com.xiaoyi.aimodel.service.AiConfigChangedEvent;
import com.xiaoyi.aimodel.service.AiModelService;
import com.xiaoyi.aimodel.service.AiProviderService;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.event.ApplicationEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class AiModelServiceTest {

    @Mock
    private AiModelRepository modelRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private AiProviderService providerService;
    @Mock
    private ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    @Mock
    private AuditService auditService;

    private AiModelService modelService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                @SuppressWarnings("unchecked")
                Supplier<Object> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        modelService = new AiModelService(modelRepository, tenantContextAccessor, providerService, eventPublisher, auditService);
    }

    @Test
    void create_shouldPersistManualSource() {
        when(modelRepository.existsByProviderCodeAndModelCodeAndTenantId("openai", "gpt-4o", "system")).thenReturn(false);
        when(modelRepository.save(any(AiModel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(providerService.getSystemProvider("openai")).thenReturn(systemProvider());

        AiModel model = modelService.create(
            "system",
            new AiModelCreateRequest(
                "gpt-4o",
                "openai",
                "GPT-4o",
                "chat",
                128000,
                4096,
                true,
                true,
                BigDecimal.ONE,
                BigDecimal.TEN,
                0.7
            )
        );

        assertNotNull(model);
        assertEquals(AiMetadataSource.MANUAL, model.getSource());
    }

    @Test
    void update_shouldPreserveExistingSource() {
        AiModel existing = buildModel();
        existing.setSource(AiMetadataSource.MODELS_DEV);
        when(modelRepository.findByProviderCodeAndModelCodeAndTenantId("openai", "gpt-4o", "system"))
            .thenReturn(Optional.of(existing));
        when(modelRepository.update(any(AiModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiModel updated = modelService.update(
            "system",
            "openai",
            "gpt-4o",
            new AiModelUpdateRequest("GPT-4o Updated", null, null, null, null, null, null, null, null)
        );

        assertEquals("GPT-4o Updated", updated.getModelName());
        assertEquals(AiMetadataSource.MODELS_DEV, updated.getSource());
    }

    @Test
    void updateStatus_shouldPreserveExistingSource() {
        AiModel existing = buildModel();
        existing.setSource(AiMetadataSource.MANUAL);
        when(modelRepository.findByProviderCodeAndModelCodeAndTenantId("openai", "gpt-4o", "system"))
            .thenReturn(Optional.of(existing));
        when(modelRepository.update(any(AiModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiModel updated = modelService.updateStatus("system", "openai", "gpt-4o", AiConfigStatus.DISABLED);

        assertEquals(AiConfigStatus.DISABLED, updated.getStatus());
        assertEquals(AiMetadataSource.MANUAL, updated.getSource());
    }

    private AiProvider systemProvider() {
        AiProvider provider = new AiProvider();
        provider.setProviderCode("openai");
        provider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        provider.setStatus(AiConfigStatus.ENABLED);
        return provider;
    }

    private AiModel buildModel() {
        AiModel model = new AiModel();
        model.setModelCode("gpt-4o");
        model.setProviderCode("openai");
        model.setModelName("GPT-4o");
        model.setCapability("chat");
        model.setContextWindow(128000);
        model.setOutputLimit(4096);
        model.setReasoning(true);
        model.setToolCall(true);
        model.setStatus(AiConfigStatus.ENABLED);
        return model;
    }
}
