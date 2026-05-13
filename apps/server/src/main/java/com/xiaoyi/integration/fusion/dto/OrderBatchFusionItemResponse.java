package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record OrderBatchFusionItemResponse(String rawRecordId, boolean success, String orderId) {
}
