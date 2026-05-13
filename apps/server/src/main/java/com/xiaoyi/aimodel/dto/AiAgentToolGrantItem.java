package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Serdeable
public record AiAgentToolGrantItem(
    @NotBlank @Size(max = 64) String toolCode,
    String constraints,
    @Size(max = 512) String description
) {
}
