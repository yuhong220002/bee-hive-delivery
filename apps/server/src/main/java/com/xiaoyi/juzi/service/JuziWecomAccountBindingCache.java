package com.xiaoyi.juzi.service;

import jakarta.inject.Singleton;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
public class JuziWecomAccountBindingCache {
    private final Map<String, JuziWecomAccountBindingService.BindingTarget> bindingCache = new ConcurrentHashMap<>();
    private final Map<String, String> sendTokenCache = new ConcurrentHashMap<>();

    public Optional<JuziWecomAccountBindingService.BindingTarget> getBinding(String tenantId, String imBotId) {
        String key = bindingKey(tenantId, imBotId);
        if (key == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(bindingCache.get(key));
    }

    public void putBinding(String tenantId, String imBotId, JuziWecomAccountBindingService.BindingTarget bindingTarget) {
        String key = bindingKey(tenantId, imBotId);
        if (key == null || bindingTarget == null) {
            return;
        }
        bindingCache.put(key, bindingTarget);
    }

    public void invalidateBinding(String tenantId, String imBotId) {
        String key = bindingKey(tenantId, imBotId);
        if (key == null) {
            return;
        }
        bindingCache.remove(key);
    }

    public Optional<String> getSendToken(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(sendTokenCache.get(sendTokenKey(tenantId)));
    }

    public void putSendToken(String tenantId, String token) {
        if (tenantId == null || tenantId.isBlank() || token == null || token.isBlank()) {
            return;
        }
        sendTokenCache.put(sendTokenKey(tenantId), token);
    }

    public void invalidateSendToken(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return;
        }
        sendTokenCache.remove(sendTokenKey(tenantId));
    }

    private String sendTokenKey(String tenantId) {
        return tenantId.trim();
    }

    private String bindingKey(String tenantId, String imBotId) {
        if (tenantId == null || tenantId.isBlank() || imBotId == null || imBotId.isBlank()) {
            return null;
        }
        return tenantId.trim() + "::" + imBotId.trim();
    }
}
