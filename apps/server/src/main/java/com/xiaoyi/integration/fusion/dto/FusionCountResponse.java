package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record FusionCountResponse(int successCount, int failureCount) {
}
