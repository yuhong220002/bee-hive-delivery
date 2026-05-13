package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Serdeable
public record AiProviderAuthCreateRequest(
    @NotBlank String providerCode,
    @NotNull AiProviderAuthType authType,
    @NotBlank String authPayload,
    String description
) {
}
