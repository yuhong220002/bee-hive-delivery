package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigCategory;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Serdeable
public record AiReplyStyleCreateRequest(
    @NotBlank @Size(max = 64) String styleCode,
    @NotBlank @Size(max = 128) String styleName,
    @NotBlank String stylePrompt,
    AiConfigCategory category,
    @Size(max = 512) String description
) {
}
