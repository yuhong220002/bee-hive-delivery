package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record AiAgentResponse(
    String id,
    String tenantId,
    String agentCode,
    String agentName,
    String personaId,
    String replyStyleId,
    AiConfigStatus status,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
}
