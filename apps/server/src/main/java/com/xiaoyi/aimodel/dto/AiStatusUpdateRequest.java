package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotNull;

@Serdeable
public record AiStatusUpdateRequest(@NotNull AiConfigStatus status) {
}
