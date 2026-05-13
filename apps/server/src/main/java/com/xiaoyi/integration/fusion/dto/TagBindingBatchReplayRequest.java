package com.xiaoyi.integration.fusion.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record TagBindingBatchReplayRequest(String sourceType, List<String> rawRecordIds, Boolean stopOnError) {
}
