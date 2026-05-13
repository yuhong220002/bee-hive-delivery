package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record XiaofeiChatResponse(
    String reply
) {
}
