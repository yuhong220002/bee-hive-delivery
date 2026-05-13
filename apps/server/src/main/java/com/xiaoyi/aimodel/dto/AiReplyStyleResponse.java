package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record AiReplyStyleResponse(
    String id,
    String tenantId,
    String styleCode,
    String styleName,
    String stylePrompt,
    AiConfigCategory category,
    AiConfigStatus status,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
}
