package com.xiaoyi.industryknowledge.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record IndustryKnowledgeResponse(
    String id,
    String question,
    String answer,
    String createdTime,
    String updatedTime
) {
}
