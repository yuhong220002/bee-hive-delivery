package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record AiProviderAuthResponse(
    String id,
    String tenantId,
    String providerCode,
    AiProviderAuthType authType,
    String authPayloadMasked,
    AiConfigStatus status,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
}
