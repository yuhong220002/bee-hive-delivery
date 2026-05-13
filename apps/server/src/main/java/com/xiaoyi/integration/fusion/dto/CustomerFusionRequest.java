package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record CustomerFusionRequest(String sourceType, String rawRecordId, String replayReason) {
}
