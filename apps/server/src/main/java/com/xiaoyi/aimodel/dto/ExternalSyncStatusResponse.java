package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.time.OffsetDateTime;

@Serdeable
public record ExternalSyncStatusResponse(
    OffsetDateTime lastExecutedAt,
    String lastEtag,
    String lastStatus
) {
}
