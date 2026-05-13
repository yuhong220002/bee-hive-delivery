package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record TagBindingBatchReplayItemResponse(String rawRecordId, boolean success, int bindingCount) {
}
