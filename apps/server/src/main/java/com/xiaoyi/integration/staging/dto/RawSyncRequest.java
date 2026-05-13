package com.xiaoyi.integration.staging.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record RawSyncRequest(String configId) {
}
