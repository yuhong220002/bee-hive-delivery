package com.xiaoyi.inbox.websocket;

import com.xiaoyi.inbox.dto.ChatMessageResponse;
import com.xiaoyi.inbox.dto.InboxConversationResponse;
import com.xiaoyi.inbox.dto.InboxSendAttemptResponse;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.sidebar.InboxSidebarInsightState;
import com.xiaoyi.inbox.sidebar.InboxSidebarSuggestedRepliesState;
import io.micronaut.serde.annotation.Serdeable;

import java.util.Map;

public final class InboxMessagesWebSocketProtocol {
    private InboxMessagesWebSocketProtocol() {
    }

    @Serdeable
    public record Command(
        String type,
        String clientCommandId,
        Long timestamp,
        Map<String, Object> payload
    ) {
    }

    @Serdeable
    public record Ack(
        String type,
        String clientCommandId,
        int status,
        String message,
        String errorCode,
        Object payload
    ) {
        public Ack {
            type = "ack";
        }

        public Ack(String clientCommandId, int status, String message, String errorCode, Object payload) {
            this("ack", clientCommandId, status, message, errorCode, payload);
        }
    }

    @Serdeable
    public record AuthenticatePayload(String token) {
    }

    @Serdeable
    public record AuthenticateAckPayload(UserPayload user) {
    }

    @Serdeable
    public record UserPayload(String id, String username, String tenantId) {
    }

    @Serdeable
    public record FetchConversationsPayload(
        Integer page,
        Integer size,
        InboxQueueType queueType,
        InboxServiceMode serviceMode,
        Boolean intentFlagged,
        Boolean riskFlagged,
        String keyword
    ) {
    }

    @Serdeable
    public record ConversationKeyPayload(String conversationKey) {
    }

    @Serdeable
    public record TakeoverConversationPayload(String conversationKey, Long manualTakeoverUntil, String reason) {
    }

    @Serdeable
    public record StateReasonPayload(String conversationKey, String reason) {
    }

    @Serdeable
    public record PinConversationPayload(String conversationKey, Boolean pinned, String reason) {
    }

    @Serdeable
    public record BlacklistConversationPayload(String conversationKey, Boolean blacklisted, String reason) {
    }

    @Serdeable
    public record SendMessagePayload(String conversationKey, String text, String idempotencyKey) {
    }

    @Serdeable
    public record ResumePayload(String cursor) {
    }

    @Serdeable
    public record ResumeAckPayload(String cursor, int replayedCount) {
    }

    @Serdeable
    public record SidebarRefreshPayload(String conversationKey, String reason) {
    }

    @Serdeable
    public record Event(
        String type,
        String eventType,
        String eventId,
        String cursor,
        Long timestamp,
        String relatedClientCommandId,
        Object payload
    ) {
        public Event {
            type = "event";
        }

        public Event(String eventType, String eventId, String cursor, Long timestamp, String relatedClientCommandId, Object payload) {
            this("event", eventType, eventId, cursor, timestamp, relatedClientCommandId, payload);
        }
    }

    @Serdeable
    public record ConversationUpdatedPayload(String conversationKey, InboxConversationResponse conversation) {
    }

    @Serdeable
    public record MessageCreatedPayload(String conversationKey, String messageId, ChatMessageResponse message) {
    }

    @Serdeable
    public record MessageSendStatusChangedPayload(
        String conversationKey,
        String attemptId,
        String messageId,
        InboxSendAttemptResponse attempt
    ) {
    }

    @Serdeable
    public record SidebarStatusPayload(
        String conversationKey,
        InboxSidebarInsightState insightStatus,
        InboxSidebarSuggestedRepliesState suggestionStatus,
        String insightRevisionKey,
        String suggestionRevisionKey,
        Long generatedAt
    ) {
    }
}
