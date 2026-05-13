package com.xiaoyi.inbox.websocket;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.dto.ChatMessageResponse;
import com.xiaoyi.inbox.dto.InboxConversationResponse;
import com.xiaoyi.inbox.dto.InboxSendAttemptResponse;
import com.xiaoyi.inbox.config.InboxMessagesWebSocketProperties;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxSendAttempt;
import com.xiaoyi.inbox.sidebar.InboxSidebarSnapshot;
import io.micronaut.websocket.WebSocketSession;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class InboxMessagesWebSocketEventPublisher {
    private final InboxMessagesWebSocketSessionRegistry sessionRegistry;
    private final InboxMessagesWebSocketSerializer serializer;
    private final TenantContextAccessor tenantContextAccessor;
    private final InboxMessagesWebSocketProperties properties;
    private final AtomicLong cursorSequence = new AtomicLong(System.currentTimeMillis());
    private final Map<String, Deque<InboxMessagesWebSocketProtocol.Event>> replayBuffers = new ConcurrentHashMap<>();

    public void publishConversationUpdated(InboxConversation conversation) {
        if (conversation == null) {
            return;
        }
        publish(
            tenantContextAccessor.getRequiredTenantId(),
            "conversation_updated",
            new InboxMessagesWebSocketProtocol.ConversationUpdatedPayload(
                conversation.getConversationKey(),
                InboxConversationResponse.from(conversation)
            )
        );
    }

    public void publishMessageCreated(ChatMessage message) {
        if (message == null) {
            return;
        }
        publish(
            tenantContextAccessor.getRequiredTenantId(),
            "message_created",
            new InboxMessagesWebSocketProtocol.MessageCreatedPayload(
                message.getConversationKey(),
                message.getId(),
                ChatMessageResponse.from(message)
            )
        );
    }

    public void publishSendStatusChanged(InboxSendAttempt attempt) {
        if (attempt == null) {
            return;
        }
        publish(
            tenantContextAccessor.getRequiredTenantId(),
            "message_send_status_changed",
            new InboxMessagesWebSocketProtocol.MessageSendStatusChangedPayload(
                attempt.getConversationKey(),
                attempt.getId(),
                attempt.getChatMessageId(),
                InboxSendAttemptResponse.from(attempt)
            )
        );
    }

    public void publishSidebarInvalidated(String tenantId, InboxSidebarSnapshot snapshot) {
        publishSidebarEvent(tenantId, "sidebar_invalidated", snapshot);
    }

    public void publishSidebarReady(String tenantId, InboxSidebarSnapshot snapshot) {
        publishSidebarEvent(tenantId, "sidebar_ready", snapshot);
    }

    public void publishSidebarFailed(String tenantId, InboxSidebarSnapshot snapshot) {
        publishSidebarEvent(tenantId, "sidebar_failed", snapshot);
    }

    private void publishSidebarEvent(String tenantId, String eventType, InboxSidebarSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        publish(tenantId, eventType, new InboxMessagesWebSocketProtocol.SidebarStatusPayload(
            snapshot.getConversationKey(),
            snapshot.getInsightStatus(),
            snapshot.getSuggestionStatus(),
            snapshot.getInsightRevisionKey(),
            snapshot.getSuggestionRevisionKey(),
            snapshot.getGeneratedAt()
        ));
    }

    private void publish(String tenantId, String eventType, Object payload) {
        long cursorValue = cursorSequence.incrementAndGet();
        String cursor = Long.toString(cursorValue);
        InboxMessagesWebSocketProtocol.Event event = new InboxMessagesWebSocketProtocol.Event(
            eventType,
            cursor,
            cursor,
            System.currentTimeMillis(),
            null,
            payload
        );
        rememberEvent(tenantId, event);
        for (InboxMessagesWebSocketSessionContext context : sessionRegistry.snapshot()) {
            if (!context.isAuthenticated() || !tenantId.equals(context.getTenantId())) {
                continue;
            }
            WebSocketSession session = context.getSession();
            if (!session.isOpen()) {
                continue;
            }
            try {
                serializer.sendEvent(session, event);
            } catch (Exception e) {
                log.warn(
                    "messages websocket event publish failed eventType={} tenantId={} sessionId={} error={}",
                    eventType,
                    tenantId,
                    context.getSessionId(),
                    e.toString()
                );
            }
        }
    }

    public ReplayResult replaySince(String tenantId, String cursor, WebSocketSession session) {
        if (tenantId == null || tenantId.isBlank() || cursor == null || cursor.isBlank()) {
            return ReplayResult.requireResync();
        }

        long requestedCursor;
        try {
            requestedCursor = Long.parseLong(cursor.trim());
        } catch (NumberFormatException e) {
            return ReplayResult.requireResync();
        }

        Deque<InboxMessagesWebSocketProtocol.Event> buffer = replayBuffers.get(tenantId);
        if (buffer == null || buffer.isEmpty()) {
            return ReplayResult.requireResync();
        }

        List<InboxMessagesWebSocketProtocol.Event> snapshot;
        synchronized (buffer) {
            snapshot = new ArrayList<>(buffer);
        }

        long firstCursor = Long.parseLong(snapshot.getFirst().cursor());
        long latestCursor = Long.parseLong(snapshot.getLast().cursor());
        if (requestedCursor > latestCursor) {
            return ReplayResult.requireResync();
        }
        if (requestedCursor == latestCursor) {
            return new ReplayResult(false, 0);
        }
        if (requestedCursor < firstCursor) {
            return ReplayResult.requireResync();
        }

        boolean foundCursor = false;
        List<InboxMessagesWebSocketProtocol.Event> replayEvents = new ArrayList<>();
        for (InboxMessagesWebSocketProtocol.Event event : snapshot) {
            long eventCursor = Long.parseLong(event.cursor());
            if (eventCursor == requestedCursor) {
                foundCursor = true;
                continue;
            }
            if (eventCursor > requestedCursor) {
                replayEvents.add(event);
            }
        }

        if (!foundCursor && requestedCursor < latestCursor) {
            return ReplayResult.requireResync();
        }
        for (InboxMessagesWebSocketProtocol.Event event : replayEvents) {
            serializer.sendEvent(session, event);
        }
        return new ReplayResult(false, replayEvents.size());
    }

    private void rememberEvent(String tenantId, InboxMessagesWebSocketProtocol.Event event) {
        Deque<InboxMessagesWebSocketProtocol.Event> buffer = replayBuffers.computeIfAbsent(tenantId, ignored -> new ArrayDeque<>());
        synchronized (buffer) {
            buffer.addLast(event);
            while (buffer.size() > properties.getReplayBufferSize()) {
                buffer.removeFirst();
            }
        }
    }

    public record ReplayResult(boolean resyncRequired, int replayedCount) {
        static ReplayResult requireResync() {
            return new ReplayResult(true, 0);
        }
    }
}
