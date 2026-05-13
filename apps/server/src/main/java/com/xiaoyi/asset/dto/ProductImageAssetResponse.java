package com.xiaoyi.asset.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record ProductImageAssetResponse(
    String assetId,
    String url,
    String objectKey,
    String status,
    String originalFilename
) {
}
