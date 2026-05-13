package com.xiaoyi.aiproduct.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

@Serdeable
public record UpdateAiProductRequest(
    @NotBlank @Size(max = 200) String name,
    @NotBlank @Size(max = 2000) String description,
    @Size(max = 26) String photoAssetId,
    @Size(max = 500) String imageObjectKey,
    @Size(max = 255) String imageOriginalFilename,
    @NotNull @DecimalMin("0.01") BigDecimal pricingAmount,
    @NotNull @DecimalMin("0.01") BigDecimal priceRedlineAmount,
    @NotBlank @Size(max = 1000) String productLink,
    List<@Size(max = 50) String> triggerKeywords
) {
}
