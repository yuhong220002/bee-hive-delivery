package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigCategory;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Serdeable
public record AiPersonaCreateRequest(
    @NotBlank @Size(max = 64) String personaCode,
    @NotBlank @Size(max = 128) String personaName,
    String systemPrompt,
    BigDecimal temperature,
    @Positive Integer maxTokens,
    @Positive Integer maxHistoryMessages,
    AiConfigCategory category,
    @Size(max = 512) String description
) {
}
