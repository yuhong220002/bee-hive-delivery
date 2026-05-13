package com.xiaoyi.juzi.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Serdeable
public record JuziAgentBindingUpsertRequest(
    @NotBlank @Size(max = 36) String agentId,
    @NotBlank @Size(max = 64) String providerCode,
    @NotBlank @Size(max = 128) String modelCode,
    @Size(max = 512) String description
) {
}
