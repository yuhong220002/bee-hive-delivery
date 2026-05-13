package com.xiaoyi.aimodel.service;

public record AiConfigChangedEvent(
    String tenantId,
    String providerCode,
    String modelCode,
    ChangeType changeType
) {
    public enum ChangeType {
        PROVIDER,
        PROVIDER_AUTH,
        MODEL,
        AGENT
    }
}
