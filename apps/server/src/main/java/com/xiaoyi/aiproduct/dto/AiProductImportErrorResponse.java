package com.xiaoyi.aiproduct.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record AiProductImportErrorResponse(
    int rowNumber,
    String field,
    String message
) {
}
