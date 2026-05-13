package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record TagBindingReplayResponse(boolean success, int bindingCount, String errorId) {
}
