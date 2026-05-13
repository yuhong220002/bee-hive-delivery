package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record TagBindingReplayRequest(String sourceType, String rawRecordId) {
}
