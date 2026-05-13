package com.xiaoyi.platformconfig.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record PlatformConfigResponse(
    String id,
    String tenantId,
    String moduleCode,
    String moduleName,
    String configCode,
    String configName,
    String configValue,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {}
