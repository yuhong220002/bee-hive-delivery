package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;

@Serdeable
public record AiProviderAuthUpdateRequest(
    @NotBlank String authPayload,
    String description
) {
}
