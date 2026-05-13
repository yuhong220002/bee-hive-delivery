package com.xiaoyi.inbox.dto;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record ChatMessageResponse(
    String id,
    String conversationKey,
    ChatMessageDirection direction,
    ChatSenderRole senderRole,
    String senderName,
    ChatMessageType messageType,
    String textContent,
    String structuredContentJson,
    String mediaJson,
    Long occurredAt,
    Boolean recalled
) {
    public static ChatMessageResponse from(ChatMessage entity) {
        return new ChatMessageResponse(
            entity.getId(),
            entity.getConversationKey(),
            entity.getDirection(),
            entity.getSenderRole(),
            entity.getSenderName(),
            entity.getMessageType(),
            entity.getTextContent(),
            entity.getStructuredContentJson(),
            entity.getMediaJson(),
            entity.getOccurredAt(),
            entity.getRecalled()
        );
    }
}
