package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.time.OffsetDateTime;

@Serdeable
public record ExternalSyncExecuteResponse(
    String status,
    int providersAdded,
    int providersUpdated,
    int providersMissingFromUpstream,
    int providersSkippedManual,
    int modelsAdded,
    int modelsUpdated,
    int modelsMissingFromUpstream,
    int modelsSkippedManual,
    long durationMs,
    String message,
    OffsetDateTime executedAt
) {
}
