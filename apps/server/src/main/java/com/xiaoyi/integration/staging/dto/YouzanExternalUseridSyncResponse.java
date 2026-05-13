package com.xiaoyi.integration.staging.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record YouzanExternalUseridSyncResponse(boolean success, int successCount, int failureCount) {
}
