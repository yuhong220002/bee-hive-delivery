package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record OrderBatchFusionResponse(int successCount, int failureCount, List<OrderBatchFusionItemResponse> results) {
}
