package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record TagBindingBatchReplayResponse(int successCount, int failureCount, List<TagBindingBatchReplayItemResponse> results) {
}
