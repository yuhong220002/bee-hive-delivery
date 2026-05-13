package com.xiaoyi.platformconfig.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record PlatformConfigUpdateRequest(
    String configName,
    String configValue,
    String description
) {}
