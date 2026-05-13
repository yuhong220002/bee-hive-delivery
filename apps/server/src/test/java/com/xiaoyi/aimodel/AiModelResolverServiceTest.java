package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiInvokeErrorCode;
import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.exception.AiInvokeException;
import com.xiaoyi.aimodel.service.AiConfigRegistry;
import com.xiaoyi.aimodel.service.AiConfigSnapshot;
import com.xiaoyi.aimodel.service.AiModelResolverService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiModelResolverServiceTest {

    private AiConfigRegistry registry;
    private AiModelResolverService resolverService;

    @BeforeEach
    void setUp() {
        registry = new AiConfigRegistry();
        resolverService = new AiModelResolverService(registry);
    }

    @Test
    void resolve_shouldFallbackToSystemAuth() {
        AiProvider provider = provider("openai", AiConfigStatus.ENABLED);
        AiModel model = model("gpt-4o-mini", "openai", AiConfigStatus.ENABLED);
        AiProviderAuth systemAuth = auth("system", "openai", AiConfigStatus.ENABLED);

        registry.replace(new AiConfigSnapshot(
            Map.of("openai", provider),
            Map.of(AiConfigSnapshot.modelKey("openai", "gpt-4o-mini"), model),
            Map.of("system", Map.of("openai", systemAuth))
        ));

        var resolved = resolverService.resolve("tenant-a", "openai", "gpt-4o-mini");
        assertEquals("openai", resolved.provider().getProviderCode());
        assertEquals("system", resolved.auth().getTenantId());
    }

    @Test
    void resolve_shouldThrowWhenModelMissing() {
        registry.replace(AiConfigSnapshot.empty());
        AiInvokeException ex = assertThrows(AiInvokeException.class, () -> resolverService.resolve("tenant-a", "openai", "missing"));
        assertEquals(AiInvokeErrorCode.MODEL_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void resolve_shouldThrowWhenProviderAuthMissing() {
        AiProvider provider = provider("openai", AiConfigStatus.ENABLED);
        AiModel model = model("gpt-4o-mini", "openai", AiConfigStatus.ENABLED);

        registry.replace(new AiConfigSnapshot(
            Map.of("openai", provider),
            Map.of(AiConfigSnapshot.modelKey("openai", "gpt-4o-mini"), model),
            Map.of()
        ));

        AiInvokeException ex = assertThrows(AiInvokeException.class, () -> resolverService.resolve("tenant-a", "openai", "gpt-4o-mini"));
        assertEquals(AiInvokeErrorCode.PROVIDER_AUTH_MISSING, ex.getErrorCode());
    }

    private AiProvider provider(String providerCode, AiConfigStatus status) {
        AiProvider provider = new AiProvider();
        provider.setProviderCode(providerCode);
        provider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        provider.setStatus(status);
        return provider;
    }

    private AiModel model(String modelCode, String providerCode, AiConfigStatus status) {
        AiModel model = new AiModel();
        model.setModelCode(modelCode);
        model.setProviderCode(providerCode);
        model.setModelName(modelCode);
        model.setCapability("chat");
        model.setStatus(status);
        return model;
    }

    private AiProviderAuth auth(String tenantId, String providerCode, AiConfigStatus status) {
        AiProviderAuth auth = new AiProviderAuth();
        auth.setTenantId(tenantId);
        auth.setProviderCode(providerCode);
        auth.setAuthType(AiProviderAuthType.API_KEY);
        auth.setAuthPayload("sk-test-key");
        auth.setStatus(status);
        return auth;
    }
}
