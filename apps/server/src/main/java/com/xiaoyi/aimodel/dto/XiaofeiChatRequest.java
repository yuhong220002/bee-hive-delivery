package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Serdeable
public record XiaofeiChatRequest(
    @NotNull @NotBlank String message,
    List<@Valid HistoryItem> messageHistory
) {
    @Serdeable
    public record HistoryItem(
        @NotBlank String role,
        @NotBlank String content
    ) {
    }
}
