package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.enums.AiInvokeErrorCode;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.exception.AiInvokeException;
import io.micronaut.http.HttpStatus;
import jakarta.inject.Singleton;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Singleton
public class AiProviderInvokerRegistry {
    private final Map<AiProviderType, AiProviderInvoker> invokers;

    public AiProviderInvokerRegistry(List<AiProviderInvoker> discoveredInvokers) {
        Map<AiProviderType, AiProviderInvoker> map = new HashMap<>();
        for (AiProviderInvoker invoker : discoveredInvokers) {
            AiProviderType providerType = invoker.providerType();
            if (map.containsKey(providerType)) {
                throw new IllegalStateException("Duplicate invoker registered for providerType=" + providerType);
            }
            map.put(providerType, invoker);
        }
        this.invokers = Map.copyOf(map);
    }

    public AiProviderInvoker get(AiProviderType providerType) {
        AiProviderInvoker invoker = invokers.get(providerType);
        if (invoker == null) {
            throw new AiInvokeException(
                AiInvokeErrorCode.PROVIDER_TYPE_UNSUPPORTED,
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unsupported provider type: " + providerType
            );
        }
        return invoker;
    }
}
