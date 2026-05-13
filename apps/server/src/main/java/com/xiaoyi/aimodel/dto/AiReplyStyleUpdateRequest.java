package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigCategory;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.Size;

@Serdeable
public record AiReplyStyleUpdateRequest(
    @Size(max = 128) String styleName,
    String stylePrompt,
    AiConfigCategory category,
    @Size(max = 512) String description
) {
}
