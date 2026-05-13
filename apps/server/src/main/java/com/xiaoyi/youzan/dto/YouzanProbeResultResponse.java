package com.xiaoyi.youzan.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.Map;

@Serdeable
public record YouzanProbeResultResponse(
    String category,
    String apiName,
    String version,
    Map<String, Object> requestParams,
    boolean success,
    String message,
    String responseBody
) {
}
