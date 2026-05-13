package com.xiaoyi.integration.staging.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record YouzanExternalUseridSyncRequest(String configId, List<String> rawRecordIds) {
}
