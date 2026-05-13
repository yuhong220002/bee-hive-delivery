package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiProviderType;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Serdeable
public record AiProviderCreateRequest(
    @NotBlank @Size(max = 64) String providerCode,
    @NotNull AiProviderType providerType,
    @Size(max = 512) String baseUrl,
    @Size(max = 512) String docUrl,
    @Positive Integer timeoutSeconds,
    @Size(max = 512) String description
) {
}
