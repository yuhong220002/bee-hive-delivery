package com.xiaoyi.aiproduct.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record AiProductImportSummaryResponse(
    int totalRows,
    int successRows,
    int failedRows
) {
}
