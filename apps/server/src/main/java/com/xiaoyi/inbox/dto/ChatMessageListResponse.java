package com.xiaoyi.inbox.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record ChatMessageListResponse(List<ChatMessageResponse> items, boolean hasMore) {
}
