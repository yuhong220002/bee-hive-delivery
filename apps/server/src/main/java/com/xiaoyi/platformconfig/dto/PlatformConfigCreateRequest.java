package com.xiaoyi.platformconfig.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;

@Serdeable
public record PlatformConfigCreateRequest(
    @NotBlank String moduleCode,
    @NotBlank String moduleName,
    @NotBlank String configCode,
    @NotBlank String configName,
    String configValue,
    String description
) {}
