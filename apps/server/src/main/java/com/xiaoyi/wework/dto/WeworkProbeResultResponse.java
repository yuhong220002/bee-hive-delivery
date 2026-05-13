package com.xiaoyi.wework.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.Map;

@Serdeable
public record WeworkProbeResultResponse(
    String category,
    String apiName,
    Map<String, Object> requestParams,
    boolean success,
    String message,
    String responseBody
) {
}
