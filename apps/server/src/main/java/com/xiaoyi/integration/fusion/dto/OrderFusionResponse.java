package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record OrderFusionResponse(boolean success, String orderId, String assetId, String errorId) {
}
