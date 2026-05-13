package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record AiInvokeResponse(
    String modelCode,
    String providerCode,
    String content,
    AiUsageMetadata usage
) {
    public AiInvokeResponse(String modelCode, String providerCode, String content) {
        this(modelCode, providerCode, content, null);
    }
}
