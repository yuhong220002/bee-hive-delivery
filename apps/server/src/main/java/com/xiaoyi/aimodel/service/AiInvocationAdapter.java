package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import jakarta.inject.Singleton;

@Singleton
public class AiInvocationAdapter {
    private final AiProviderInvokerRegistry invokerRegistry;

    public AiInvocationAdapter(AiProviderInvokerRegistry invokerRegistry) {
        this.invokerRegistry = invokerRegistry;
    }

    public String invoke(AiProvider provider, AiModel model, String apiKey, AiChatRequest request) {
        return invokerRegistry.get(provider.getProviderType()).invoke(provider, model, apiKey, request);
    }
}
