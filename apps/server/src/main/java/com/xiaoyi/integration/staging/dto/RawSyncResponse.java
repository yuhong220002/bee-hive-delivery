package com.xiaoyi.integration.staging.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record RawSyncResponse(boolean success, int writtenCount, int failedCount) {
}
