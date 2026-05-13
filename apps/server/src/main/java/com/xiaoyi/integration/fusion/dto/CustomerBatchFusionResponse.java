package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record CustomerBatchFusionResponse(int successCount, int failureCount, List<CustomerBatchFusionItemResponse> results) {
}
