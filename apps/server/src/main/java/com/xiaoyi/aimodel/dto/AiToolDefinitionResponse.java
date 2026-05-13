package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record AiToolDefinitionResponse(
    String id,
    String tenantId,
    String toolCode,
    String toolName,
    String riskLevel,
    Boolean sideEffect,
    String inputSchema,
    AiConfigStatus status,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
}
