package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record CustomerFusionResponse(boolean success, String assetId, boolean mappingCreated, List<String> mergedFields, String errorId) {
}
