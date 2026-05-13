package com.xiaoyi.aiproduct.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record AiProductImportResponse(
    List<AiProductResponse> items,
    AiProductImportSummaryResponse summary,
    List<AiProductImportErrorResponse> errors
) {
}
