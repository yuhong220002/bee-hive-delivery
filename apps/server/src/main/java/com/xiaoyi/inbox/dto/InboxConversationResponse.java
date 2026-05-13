package com.xiaoyi.inbox.dto;

import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxConversationResponse(
    String id,
    String conversationKey,
    String customerKey,
    String chatId,
    String botId,
    InboxConversationType conversationType,
    String title,
    String subtitle,
    String avatar,
    String lastMessageId,
    Long lastMessageAt,
    String lastMessagePreview,
    Integer unreadCount,
    Boolean pinned,
    InboxServiceMode serviceMode,
    InboxQueueType queueType,
    String riskFlagsJson,
    String intentFlagsJson,
    String assignedAgentId,
    Long manualTakeoverUntil
) {
    public static InboxConversationResponse from(InboxConversation entity) {
        return new InboxConversationResponse(
            entity.getId(),
            entity.getConversationKey(),
            entity.getCustomerKey(),
            entity.getChatId(),
            entity.getBotId(),
            entity.getConversationType(),
            entity.getTitle(),
            entity.getSubtitle(),
            entity.getAvatar(),
            entity.getLastMessageId(),
            entity.getLastMessageAt(),
            entity.getLastMessagePreview(),
            entity.getUnreadCount(),
            entity.getPinned(),
            entity.getServiceMode(),
            entity.getQueueType(),
            entity.getRiskFlagsJson(),
            entity.getIntentFlagsJson(),
            entity.getAssignedAgentId(),
            entity.getManualTakeoverUntil()
        );
    }
}
