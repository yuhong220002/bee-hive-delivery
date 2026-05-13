package com.xiaoyi.industryknowledge.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Serdeable
public record UpdateIndustryKnowledgeRequest(
    @NotBlank @Size(max = 500) String question,
    @NotBlank @Size(max = 5000) String answer
) {
}
