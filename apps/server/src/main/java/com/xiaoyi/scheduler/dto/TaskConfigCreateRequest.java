package com.xiaoyi.scheduler.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record TaskConfigCreateRequest(
    String taskName,
    String taskCode,
    String description,
    String cronExpression,
    String defaultParamsJson,
    Boolean enabled,
    String moduleName,
    String taskMode,
    String chunkStrategy,
    String chunkExecutionMode,
    Integer maxChunkConcurrency,
    Boolean allowOverlap,
    Boolean allowManualTrigger
) {}
