package com.xiaoyi.aimodel;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiMetadataSource;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.exception.AiExternalSyncException;
import com.xiaoyi.aimodel.repository.AiModelRepository;
import com.xiaoyi.aimodel.repository.AiProviderRepository;
import com.xiaoyi.aimodel.service.ExternalSyncMutationService;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

class ExternalSyncMutationServiceTest {

    @Mock
    private AiProviderRepository providerRepository;
    @Mock
    private AiModelRepository modelRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private AuditService auditService;

    private ExternalSyncMutationService mutationService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                @SuppressWarnings("unchecked")
                Supplier<Object> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        mutationService = new ExternalSyncMutationService(
            providerRepository,
            modelRepository,
            tenantContextAccessor,
            auditService,
            new ObjectMapper()
        );
    }

    @Test
    void syncPayload_shouldThrowWhenJsonInvalid() {
        assertThrows(AiExternalSyncException.class, () -> mutationService.syncPayload("u1", "req-1", "not-json"));
    }

    @Test
    void syncPayload_shouldPropagateRequestIdToAudit() {
        String payload = """
            {
              "zai": {
                "id": "zai",
                "name": "Z.AI",
                "api": "https://api.z.ai/api/paas/v4",
                "doc": "https://docs.z.ai",
                "env": ["OPENAI_API_KEY"],
                "models": {
                  "gpt-4o-mini": {
                    "id": "gpt-4o-mini",
                    "name": "GPT-4o Mini",
                    "reasoning": true,
                    "tool_call": true,
                    "modalities": {"output": ["text"]},
                    "limit": {"context": 204800, "output": 131072},
                    "cost": {"input": 1, "output": 3.2}
                  }
                }
              }
            }
            """;
        when(providerRepository.findByTenantId("system")).thenReturn(List.of());
        when(modelRepository.findByTenantId("system")).thenReturn(List.of());

        ExternalSyncMutationService.SyncSummary summary = mutationService.syncPayload("u1", "req-1", payload);

        assertEquals(1, summary.providersAdded());
        assertEquals(1, summary.modelsAdded());
        assertEquals(0, summary.providersSkippedManual());
        assertEquals(0, summary.modelsSkippedManual());
        verify(auditService, atLeastOnce()).record(eq("u1"), eq("admin"), any(AuditAction.class), anyString(), anyString(), eq("success"), any(), eq("req-1"));

        ArgumentCaptor<AiProvider> providerCaptor = ArgumentCaptor.forClass(AiProvider.class);
        verify(providerRepository).save(providerCaptor.capture());
        assertEquals(AiMetadataSource.MODELS_DEV, providerCaptor.getValue().getSource());

        ArgumentCaptor<AiModel> modelCaptor = ArgumentCaptor.forClass(AiModel.class);
        verify(modelRepository).save(modelCaptor.capture());
        assertEquals(AiMetadataSource.MODELS_DEV, modelCaptor.getValue().getSource());
    }

    @Test
    void syncPayload_shouldUpdateModelsDevProviderBaseUrlWhenUpstreamChanges() {
        String payload = """
            {
              "zai": {
                "id": "zai",
                "name": "Z.AI upstream",
                "api": "https://new-api.example.com/v1",
                "doc": "https://docs.z.ai",
                "env": ["OPENAI_API_KEY"],
                "models": {}
              }
            }
            """;

        AiProvider modelsDevProvider = new AiProvider();
        modelsDevProvider.setProviderCode("zai");
        modelsDevProvider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        modelsDevProvider.setDescription("Z.AI old");
        modelsDevProvider.setBaseUrl("https://old-api.example.com/v1");
        modelsDevProvider.setDocUrl("https://old-docs.example.com");
        modelsDevProvider.setTimeoutSeconds(10);
        modelsDevProvider.setStatus(AiConfigStatus.DISABLED);
        modelsDevProvider.setSource(AiMetadataSource.MODELS_DEV);

        when(providerRepository.findByTenantId("system")).thenReturn(List.of(modelsDevProvider));
        when(modelRepository.findByTenantId("system")).thenReturn(List.of());

        ExternalSyncMutationService.SyncSummary summary = mutationService.syncPayload("u1", "req-baseurl-update", payload);

        assertEquals(0, summary.providersAdded());
        assertEquals(1, summary.providersUpdated());
        assertEquals(0, summary.providersSkippedManual());
        assertEquals(0, summary.providersMissingFromUpstream());
        assertEquals("https://new-api.example.com/v1", modelsDevProvider.getBaseUrl());
        assertEquals("Z.AI upstream", modelsDevProvider.getDescription());
        assertEquals("https://docs.z.ai", modelsDevProvider.getDocUrl());

        verify(providerRepository, times(1)).update(modelsDevProvider);
        verify(auditService).record(eq("u1"), eq("admin"), eq(AuditAction.UPDATE), eq("ai_provider"), eq("zai"), eq("success"), any(), eq("req-baseurl-update"));
    }

    @Test
    void syncPayload_shouldSkipManualRecordsAndOnlyCountModelsDevAsMissing() {
        String payload = """
            {
              "zai": {
                "id": "zai",
                "name": "Z.AI upstream",
                "api": "https://api.z.ai/api/paas/v4",
                "doc": "https://docs.z.ai",
                "env": ["OPENAI_API_KEY"],
                "models": {
                  "gpt-4o-mini": {
                    "id": "gpt-4o-mini",
                    "name": "GPT-4o Mini upstream",
                    "reasoning": true,
                    "tool_call": true,
                    "modalities": {"output": ["text"]},
                    "limit": {"context": 204800, "output": 131072},
                    "cost": {"input": 1, "output": 3.2}
                  }
                }
              }
            }
            """;

        AiProvider manualProvider = new AiProvider();
        manualProvider.setProviderCode("zai");
        manualProvider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        manualProvider.setDescription("Manual provider");
        manualProvider.setBaseUrl("https://manual.example.com");
        manualProvider.setDocUrl("https://manual-docs.example.com");
        manualProvider.setTimeoutSeconds(20);
        manualProvider.setStatus(AiConfigStatus.ENABLED);
        manualProvider.setSource(AiMetadataSource.MANUAL);

        AiProvider modelsDevMissingProvider = new AiProvider();
        modelsDevMissingProvider.setProviderCode("missing-provider");
        modelsDevMissingProvider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        modelsDevMissingProvider.setDescription("Missing upstream provider");
        modelsDevMissingProvider.setTimeoutSeconds(10);
        modelsDevMissingProvider.setStatus(AiConfigStatus.DISABLED);
        modelsDevMissingProvider.setSource(AiMetadataSource.MODELS_DEV);

        AiProvider manualMissingProvider = new AiProvider();
        manualMissingProvider.setProviderCode("manual-missing-provider");
        manualMissingProvider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        manualMissingProvider.setDescription("Manual missing provider");
        manualMissingProvider.setTimeoutSeconds(10);
        manualMissingProvider.setStatus(AiConfigStatus.ENABLED);
        manualMissingProvider.setSource(AiMetadataSource.MANUAL);

        AiModel manualModel = new AiModel();
        manualModel.setProviderCode("zai");
        manualModel.setModelCode("gpt-4o-mini");
        manualModel.setModelName("Manual model");
        manualModel.setCapability("image");
        manualModel.setContextWindow(1024);
        manualModel.setOutputLimit(256);
        manualModel.setReasoning(Boolean.FALSE);
        manualModel.setToolCall(Boolean.FALSE);
        manualModel.setCostInput(new BigDecimal("9.9000"));
        manualModel.setCostOutput(new BigDecimal("8.8000"));
        manualModel.setStatus(AiConfigStatus.ENABLED);
        manualModel.setSource(AiMetadataSource.MANUAL);

        AiModel modelsDevMissingModel = new AiModel();
        modelsDevMissingModel.setProviderCode("missing-provider");
        modelsDevMissingModel.setModelCode("missing-model");
        modelsDevMissingModel.setModelName("Missing upstream model");
        modelsDevMissingModel.setCapability("text");
        modelsDevMissingModel.setStatus(AiConfigStatus.DISABLED);
        modelsDevMissingModel.setSource(AiMetadataSource.MODELS_DEV);

        AiModel manualMissingModel = new AiModel();
        manualMissingModel.setProviderCode("manual-missing-provider");
        manualMissingModel.setModelCode("manual-missing-model");
        manualMissingModel.setModelName("Manual missing model");
        manualMissingModel.setCapability("text");
        manualMissingModel.setStatus(AiConfigStatus.ENABLED);
        manualMissingModel.setSource(AiMetadataSource.MANUAL);

        when(providerRepository.findByTenantId("system")).thenReturn(List.of(manualProvider, modelsDevMissingProvider, manualMissingProvider));
        when(modelRepository.findByTenantId("system")).thenReturn(List.of(manualModel, modelsDevMissingModel, manualMissingModel));

        ExternalSyncMutationService.SyncSummary summary = mutationService.syncPayload("u1", "req-2", payload);

        assertEquals(0, summary.providersAdded());
        assertEquals(0, summary.providersUpdated());
        assertEquals(1, summary.providersMissingFromUpstream());
        assertEquals(1, summary.providersSkippedManual());
        assertEquals(0, summary.modelsAdded());
        assertEquals(0, summary.modelsUpdated());
        assertEquals(1, summary.modelsMissingFromUpstream());
        assertEquals(1, summary.modelsSkippedManual());

        verify(providerRepository, never()).update(any(AiProvider.class));
        verify(modelRepository, never()).update(any(AiModel.class));
        verify(providerRepository, never()).save(any(AiProvider.class));
        verify(modelRepository, never()).save(any(AiModel.class));

        assertEquals("Manual provider", manualProvider.getDescription());
        assertEquals("https://manual.example.com", manualProvider.getBaseUrl());
        assertEquals("https://manual-docs.example.com", manualProvider.getDocUrl());
        assertEquals("Manual model", manualModel.getModelName());
        assertEquals("image", manualModel.getCapability());
        assertEquals(new BigDecimal("9.9000"), manualModel.getCostInput());
        assertEquals(new BigDecimal("8.8000"), manualModel.getCostOutput());

        verify(auditService).record(eq("u1"), eq("admin"), eq(AuditAction.DELETE), eq("ai_provider"), eq("missing-provider"), eq("success"), any(), eq("req-2"));
        verify(auditService).record(eq("u1"), eq("admin"), eq(AuditAction.DELETE), eq("ai_model"), eq("missing-model"), eq("success"), any(), eq("req-2"));
        verify(auditService, never()).record(eq("u1"), eq("admin"), eq(AuditAction.DELETE), eq("ai_provider"), eq("manual-missing-provider"), anyString(), any(), eq("req-2"));
        verify(auditService, never()).record(eq("u1"), eq("admin"), eq(AuditAction.DELETE), eq("ai_model"), eq("manual-missing-model"), anyString(), any(), eq("req-2"));
        assertNotNull(summary);
    }
}
