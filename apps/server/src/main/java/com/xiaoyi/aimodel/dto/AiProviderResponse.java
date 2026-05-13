package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderType;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record AiProviderResponse(
    String id,
    String tenantId,
    String providerCode,
    AiProviderType providerType,
    String baseUrl,
    String docUrl,
    Integer timeoutSeconds,
    AiConfigStatus status,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
}
