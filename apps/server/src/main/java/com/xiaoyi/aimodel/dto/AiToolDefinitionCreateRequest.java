package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Serdeable
public record AiToolDefinitionCreateRequest(
    @NotBlank @Size(max = 64) String toolCode,
    @NotBlank @Size(max = 128) String toolName,
    @Size(max = 16) String riskLevel,
    Boolean sideEffect,
    String inputSchema,
    @Size(max = 512) String description
) {
}
