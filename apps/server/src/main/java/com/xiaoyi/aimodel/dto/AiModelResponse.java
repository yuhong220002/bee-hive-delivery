package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import io.micronaut.serde.annotation.Serdeable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Serdeable
public record AiModelResponse(
    String id,
    String tenantId,
    String modelCode,
    String providerCode,
    String modelName,
    String capability,
    Integer contextWindow,
    Integer outputLimit,
    Boolean reasoning,
    Boolean toolCall,
    BigDecimal costInput,
    BigDecimal costOutput,
    Double temperatureDefault,
    AiConfigStatus status,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
}
