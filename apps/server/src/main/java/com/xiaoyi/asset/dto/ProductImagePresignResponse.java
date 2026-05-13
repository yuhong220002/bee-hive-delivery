package com.xiaoyi.asset.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.Map;

@Serdeable
public record ProductImagePresignResponse(
    String objectKey,
    String uploadUrl,
    Map<String, String> headers,
    Long expireAt,
    Long maxFileSize
) {
}
