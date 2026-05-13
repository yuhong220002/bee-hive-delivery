package com.xiaoyi.inbox.dto;

import com.xiaoyi.inbox.entity.InboxConversationStateLog;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record InboxConversationStateLogResponse(
    String id,
    String conversationKey,
    String actionType,
    String beforeStateJson,
    String afterStateJson,
    String operatorId,
    String reason,
    LocalDateTime createdTime
) {
    public static InboxConversationStateLogResponse from(InboxConversationStateLog entity) {
        return new InboxConversationStateLogResponse(
            entity.getId(),
            entity.getConversationKey(),
            entity.getActionType().name(),
            entity.getBeforeStateJson(),
            entity.getAfterStateJson(),
            entity.getOperatorId(),
            entity.getReason(),
            entity.getCreatedTime()
        );
    }
}
