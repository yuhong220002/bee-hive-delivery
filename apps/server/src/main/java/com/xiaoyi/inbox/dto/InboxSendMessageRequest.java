package com.xiaoyi.inbox.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxSendMessageRequest(String text) {
}
