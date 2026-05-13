package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Serdeable
public record AiAgentToolGrantUpsertRequest(@NotNull List<@Valid AiAgentToolGrantItem> grants) {
}
