package com.xiaoyi.aiproduct.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record AiProductResponse(
    String id,
    String photoAssetId,
    String photo,
    String name,
    String description,
    String pricing,
    String priceRedline,
    String creator,
    String updatedAt,
    String link,
    List<String> triggerKeywords,
    String status,
    String source
) {
}
