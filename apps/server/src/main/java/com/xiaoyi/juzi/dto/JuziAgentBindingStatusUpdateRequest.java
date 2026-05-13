package com.xiaoyi.juzi.dto;

import com.xiaoyi.juzi.entity.JuziAgentBindingStatus;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotNull;

@Serdeable
public record JuziAgentBindingStatusUpdateRequest(@NotNull JuziAgentBindingStatus status) {
}
