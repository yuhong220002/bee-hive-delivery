package com.xiaoyi.inbox.dto;

import com.xiaoyi.inbox.entity.InboxSendAttempt;
import com.xiaoyi.inbox.entity.InboxSendAttemptStatus;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxSendAttemptResponse(
    String attemptId,
    String conversationKey,
    String idempotencyKey,
    InboxSendAttemptStatus status,
    String providerRequestId,
    String providerMessageId,
    String chatMessageId,
    String failureCode,
    String failureMessage,
    Long acceptedAt,
    Long sentAt
) {
    public static InboxSendAttemptResponse from(InboxSendAttempt attempt) {
        return new InboxSendAttemptResponse(
            attempt.getId(),
            attempt.getConversationKey(),
            attempt.getIdempotencyKey(),
            attempt.getStatus(),
            attempt.getProviderRequestId(),
            attempt.getProviderMessageId(),
            attempt.getChatMessageId(),
            attempt.getFailureCode(),
            attempt.getFailureMessage(),
            attempt.getAcceptedAt(),
            attempt.getSentAt()
        );
    }
}
