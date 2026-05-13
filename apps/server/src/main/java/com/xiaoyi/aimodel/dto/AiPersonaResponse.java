package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import io.micronaut.serde.annotation.Serdeable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Serdeable
public record AiPersonaResponse(
    String id,
    String tenantId,
    String personaCode,
    String personaName,
    String systemPrompt,
    BigDecimal temperature,
    Integer maxTokens,
    Integer maxHistoryMessages,
    AiConfigCategory category,
    AiConfigStatus status,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
}
