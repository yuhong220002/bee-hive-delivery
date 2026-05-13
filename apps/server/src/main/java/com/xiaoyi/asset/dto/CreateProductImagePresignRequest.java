package com.xiaoyi.asset.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Serdeable
public record CreateProductImagePresignRequest(
    @NotBlank @Size(max = 255) String filename,
    @NotBlank @Size(max = 100) String contentType,
    @NotNull @Positive Long fileSize
) {
}
