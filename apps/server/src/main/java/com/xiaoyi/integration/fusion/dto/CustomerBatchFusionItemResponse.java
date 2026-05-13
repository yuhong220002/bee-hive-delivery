package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record CustomerBatchFusionItemResponse(String rawRecordId, boolean success, String assetId) {
}
