package com.xiaoyi.inbox.service;

import com.xiaoyi.inbox.entity.InboxConversationType;

public record InboxProjectionSnapshot(
    String conversationKey,
    String customerKey,
    String chatId,
    String botId,
    InboxConversationType conversationType,
    String title,
    String avatar,
    String lastMessageId,
    Long lastMessageAt,
    String lastMessagePreview,
    boolean inboundCustomerMessage
) {
}
