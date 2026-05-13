package com.xiaoyi.scheduler.dto;

import io.micronaut.serde.annotation.Serdeable;
import java.time.LocalDateTime;

@Serdeable
public record TaskConfigResponse(
    String id,
    String taskName,
    String taskCode,
    String description,
    String cronExpression,
    String defaultParamsJson,
    boolean enabled,
    String moduleName,
    String taskMode,
    String chunkStrategy,
    String chunkExecutionMode,
    int maxChunkConcurrency,
    boolean allowOverlap,
    boolean allowManualTrigger,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {}
