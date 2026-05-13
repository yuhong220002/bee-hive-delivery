package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;

import java.util.Map;

@Serdeable
public record AiInvokeRequest(
    @NotBlank String providerCode,
    @NotBlank String modelCode,
    @NotBlank String prompt,
    Double temperature,
    Map<String, Object> options
) {
}
