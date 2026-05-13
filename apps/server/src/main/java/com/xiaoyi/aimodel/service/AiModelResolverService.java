package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiInvokeErrorCode;
import com.xiaoyi.aimodel.exception.AiInvokeException;
import io.micronaut.http.HttpStatus;
import jakarta.inject.Singleton;

@Singleton
public class AiModelResolverService {
    private final AiConfigRegistry configRegistry;

    public AiModelResolverService(AiConfigRegistry configRegistry) {
        this.configRegistry = configRegistry;
    }

    public ResolvedModel resolve(String tenantId, String providerCode, String modelCode) {
        AiConfigSnapshot snapshot = configRegistry.getSnapshot();
        AiModel model = snapshot.findModel(providerCode, modelCode);
        if (model == null) {
            throw new AiInvokeException(AiInvokeErrorCode.MODEL_NOT_FOUND, HttpStatus.NOT_FOUND, "Model not found: " + providerCode + "/" + modelCode);
        }
        if (model.getStatus() != AiConfigStatus.ENABLED) {
            throw new AiInvokeException(AiInvokeErrorCode.MODEL_DISABLED, HttpStatus.FORBIDDEN, "Model disabled: " + providerCode + "/" + modelCode);
        }

        AiProvider provider = snapshot.providersByCode().get(model.getProviderCode());
        if (provider == null || provider.getStatus() != AiConfigStatus.ENABLED) {
            throw new AiInvokeException(AiInvokeErrorCode.PROVIDER_DISABLED, HttpStatus.FORBIDDEN, "Provider disabled: " + model.getProviderCode());
        }

        AiProviderAuth auth = snapshot.findProviderAuth(tenantId, provider.getProviderCode());
        if (auth == null) {
            auth = snapshot.findProviderAuth("system", provider.getProviderCode());
        }
        if (auth == null || auth.getStatus() != AiConfigStatus.ENABLED) {
            throw new AiInvokeException(AiInvokeErrorCode.PROVIDER_AUTH_MISSING, HttpStatus.NOT_FOUND, "Provider auth missing: " + provider.getProviderCode());
        }

        return new ResolvedModel(model, provider, auth);
    }

    public record ResolvedModel(AiModel model, AiProvider provider, AiProviderAuth auth) {
    }
}
