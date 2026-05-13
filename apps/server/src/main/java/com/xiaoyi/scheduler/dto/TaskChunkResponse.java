package com.xiaoyi.scheduler.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record TaskChunkResponse(
    String id,
    String runId,
    int chunkNo,
    String chunkKey,
    String status,
    String chunkType,
    String paramsJson,
    String scheduleStrategy,
    String scheduleParamsJson,
    LocalDateTime scheduledAt,
    Long recordCount,
    long processedCount,
    long successCount,
    long failedCount,
    long skippedCount,
    int retryCount,
    int maxRetryCount,
    String errorMessage,
    LocalDateTime startedAt,
    LocalDateTime endedAt,
    LocalDateTime heartbeatAt,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {}
