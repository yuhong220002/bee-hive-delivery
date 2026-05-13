package com.xiaoyi.scheduler.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record TaskRunResponse(
    String id,
    String taskConfigId,
    String taskCode,
    String triggerType,
    String status,
    int totalChunkCount,
    int pendingChunkCount,
    int runningChunkCount,
    int successChunkCount,
    int failedChunkCount,
    Long totalRecordCount,
    long processedRecordCount,
    long successRecordCount,
    long failedRecordCount,
    long skippedRecordCount,
    String progressStage,
    String progressMessage,
    String controlRequested,
    String lastErrorMessage,
    LocalDateTime startedAt,
    LocalDateTime endedAt,
    LocalDateTime heartbeatAt,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {}
