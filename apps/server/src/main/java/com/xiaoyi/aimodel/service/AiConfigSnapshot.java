package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.entity.AiProviderAuth;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public record AiConfigSnapshot(
    Map<String, AiProvider> providersByCode,
    Map<String, AiModel> modelsByProviderAndCode,
    Map<String, Map<String, AiProviderAuth>> authByTenantAndProvider
) {
    public static AiConfigSnapshot empty() {
        return new AiConfigSnapshot(Map.of(), Map.of(), Map.of());
    }

    public AiProviderAuth findProviderAuth(String tenantId, String providerCode) {
        Map<String, AiProviderAuth> tenantMap = authByTenantAndProvider.get(tenantId);
        if (tenantMap == null) {
            return null;
        }
        return tenantMap.get(providerCode);
    }

    public AiConfigSnapshot withAuthSlice(String tenantId, String providerCode, AiProviderAuth auth) {
        Map<String, Map<String, AiProviderAuth>> newAuthMap = new HashMap<>(authByTenantAndProvider);
        Map<String, AiProviderAuth> tenantMap = new HashMap<>(newAuthMap.getOrDefault(tenantId, Map.of()));
        if (auth == null) {
            tenantMap.remove(providerCode);
        } else {
            tenantMap.put(providerCode, auth);
        }
        newAuthMap.put(tenantId, Collections.unmodifiableMap(tenantMap));
        return new AiConfigSnapshot(providersByCode, modelsByProviderAndCode, Collections.unmodifiableMap(newAuthMap));
    }

    public AiModel findModel(String providerCode, String modelCode) {
        return modelsByProviderAndCode.get(modelKey(providerCode, modelCode));
    }

    public static String modelKey(String providerCode, String modelCode) {
        return providerCode + "::" + modelCode;
    }
}
