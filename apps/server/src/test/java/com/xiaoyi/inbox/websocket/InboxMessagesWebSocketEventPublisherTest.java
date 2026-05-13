package com.xiaoyi.inbox.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.common.tenant.DefaultTenantContextAccessor;
import com.xiaoyi.inbox.config.InboxMessagesWebSocketProperties;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxSendAttempt;
import com.xiaoyi.inbox.entity.InboxSendAttemptStatus;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.sidebar.InboxSidebarClaimState;
import com.xiaoyi.inbox.sidebar.InboxSidebarInsightState;
import com.xiaoyi.inbox.sidebar.InboxSidebarSnapshot;
import com.xiaoyi.inbox.sidebar.InboxSidebarSuggestedRepliesState;
import io.micronaut.http.MediaType;
import io.micronaut.websocket.WebSocketSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InboxMessagesWebSocketEventPublisherTest {
    private DefaultTenantContextAccessor tenantContextAccessor;
    private InboxMessagesWebSocketSessionRegistry sessionRegistry;
    private InboxMessagesWebSocketEventPublisher eventPublisher;
    private ObjectMapper objectMapper;
    private WebSocketSession tenantSession;
    private WebSocketSession otherTenantSession;
    private InboxMessagesWebSocketProperties properties;

    @BeforeEach
    void setUp() {
        tenantContextAccessor = new DefaultTenantContextAccessor();
        objectMapper = new ObjectMapper();
        properties = new InboxMessagesWebSocketProperties();
        properties.setReplayBufferSize(2);
        sessionRegistry = new InboxMessagesWebSocketSessionRegistry(properties);
        eventPublisher = new InboxMessagesWebSocketEventPublisher(
            sessionRegistry,
            new InboxMessagesWebSocketSerializer(objectMapper),
            tenantContextAccessor,
            properties
        );

        tenantSession = Mockito.mock(WebSocketSession.class);
        Mockito.when(tenantSession.getId()).thenReturn("session-tenant");
        Mockito.when(tenantSession.isOpen()).thenReturn(true);
        var tenantContext = sessionRegistry.register(tenantSession);
        tenantContext.authenticate("tenant-1", "operator-1", "admin", "jti-1", System.currentTimeMillis());

        otherTenantSession = Mockito.mock(WebSocketSession.class);
        Mockito.when(otherTenantSession.getId()).thenReturn("session-other");
        Mockito.when(otherTenantSession.isOpen()).thenReturn(true);
        var otherContext = sessionRegistry.register(otherTenantSession);
        otherContext.authenticate("tenant-2", "operator-2", "other", "jti-2", System.currentTimeMillis());
    }

    @Test
    void publishMessageCreatedShouldBroadcastOnlyToSameTenantWithStableKeys() throws Exception {
        ChatMessage message = new ChatMessage();
        message.setId("message-1");
        message.setConversationKey("conversation-1");
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(ChatSenderRole.CUSTOMER);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent("hello");
        message.setOccurredAt(1743128000000L);

        tenantContextAccessor.withTenantId("tenant-1", () -> {
            eventPublisher.publishMessageCreated(message);
            return null;
        });

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(tenantSession).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> event = objectMapper.readValue(rawMessageCaptor.getValue(), Map.class);
        assertEquals("event", event.get("type"));
        assertEquals("message_created", event.get("eventType"));
        assertNotNull(event.get("eventId"));
        assertEquals(event.get("eventId"), event.get("cursor"));
        Map<?, ?> payload = (Map<?, ?>) event.get("payload");
        assertEquals("conversation-1", payload.get("conversationKey"));
        assertEquals("message-1", payload.get("messageId"));
        Mockito.verify(otherTenantSession, Mockito.never()).sendSync(Mockito.anyString(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
    }

    @Test
    void publishSendStatusChangedShouldCarryAttemptAndMessageKeys() throws Exception {
        InboxSendAttempt attempt = new InboxSendAttempt();
        attempt.setId("attempt-1");
        attempt.setConversationKey("conversation-1");
        attempt.setChatMessageId("message-1");
        attempt.setIdempotencyKey("idem-1");
        attempt.setStatus(InboxSendAttemptStatus.SENT);

        tenantContextAccessor.withTenantId("tenant-1", () -> {
            eventPublisher.publishSendStatusChanged(attempt);
            return null;
        });

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(tenantSession).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> event = objectMapper.readValue(rawMessageCaptor.getValue(), Map.class);
        Map<?, ?> payload = (Map<?, ?>) event.get("payload");
        Map<?, ?> attemptPayload = (Map<?, ?>) payload.get("attempt");
        assertEquals("message_send_status_changed", event.get("eventType"));
        assertEquals("attempt-1", payload.get("attemptId"));
        assertEquals("message-1", payload.get("messageId"));
        assertEquals("idem-1", attemptPayload.get("idempotencyKey"));
    }

    @Test
    void publishConversationUpdatedShouldCarryConversationPrimaryKey() throws Exception {
        InboxConversation conversation = new InboxConversation();
        conversation.setId("conversation-row-1");
        conversation.setConversationKey("conversation-1");
        conversation.setCustomerKey("customer-1");
        conversation.setChatId("chat-1");
        conversation.setBotId("bot-1");
        conversation.setConversationType(InboxConversationType.PRIVATE);
        conversation.setQueueType(InboxQueueType.MANUAL_QUEUE);
        conversation.setServiceMode(InboxServiceMode.MANUAL);

        tenantContextAccessor.withTenantId("tenant-1", () -> {
            eventPublisher.publishConversationUpdated(conversation);
            return null;
        });

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(tenantSession).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> event = objectMapper.readValue(rawMessageCaptor.getValue(), Map.class);
        Map<?, ?> payload = (Map<?, ?>) event.get("payload");
        assertEquals("conversation_updated", event.get("eventType"));
        assertEquals("conversation-1", payload.get("conversationKey"));
    }

    @Test
    void replaySinceShouldReplayOnlyNewerEventsWhenCursorIsBuffered() {
        tenantContextAccessor.withTenantId("tenant-1", () -> {
            eventPublisher.publishMessageCreated(buildMessage("message-1", "conversation-1"));
            eventPublisher.publishMessageCreated(buildMessage("message-2", "conversation-1"));
            return null;
        });

        ArgumentCaptor<String> initialCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(tenantSession, Mockito.times(2)).sendSync(initialCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        String firstCursor = String.valueOf(readEvent(initialCaptor.getAllValues().get(0)).get("cursor"));

        Mockito.clearInvocations(tenantSession);

        var replayResult = eventPublisher.replaySince("tenant-1", firstCursor, tenantSession);

        assertEquals(false, replayResult.resyncRequired());
        assertEquals(1, replayResult.replayedCount());

        ArgumentCaptor<String> replayCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(tenantSession).sendSync(replayCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> replayedEvent = readEvent(replayCaptor.getValue());
        Map<?, ?> payload = (Map<?, ?>) replayedEvent.get("payload");
        assertEquals("message-2", payload.get("messageId"));
    }

    @Test
    void replaySinceShouldRequestResyncWhenCursorFallsOutOfBuffer() {
        tenantContextAccessor.withTenantId("tenant-1", () -> {
            eventPublisher.publishMessageCreated(buildMessage("message-1", "conversation-1"));
            eventPublisher.publishMessageCreated(buildMessage("message-2", "conversation-1"));
            eventPublisher.publishMessageCreated(buildMessage("message-3", "conversation-1"));
            return null;
        });

        ArgumentCaptor<String> initialCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(tenantSession, Mockito.times(3)).sendSync(initialCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        String expiredCursor = String.valueOf(readEvent(initialCaptor.getAllValues().get(0)).get("cursor"));

        Mockito.clearInvocations(tenantSession);

        var replayResult = eventPublisher.replaySince("tenant-1", expiredCursor, tenantSession);

        assertEquals(true, replayResult.resyncRequired());
        assertEquals(0, replayResult.replayedCount());
    }

    @Test
    void replaySinceShouldRequestResyncWhenReplayBufferIsEmpty() {
        var replayResult = eventPublisher.replaySince("tenant-1", "100", tenantSession);

        assertTrue(replayResult.resyncRequired());
        assertEquals(0, replayResult.replayedCount());
        Mockito.verify(tenantSession, Mockito.never()).sendSync(Mockito.anyString(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
    }

    @Test
    void replaySinceShouldRequestResyncWhenCursorPointsToFutureEvent() {
        tenantContextAccessor.withTenantId("tenant-1", () -> {
            eventPublisher.publishMessageCreated(buildMessage("message-1", "conversation-1"));
            eventPublisher.publishMessageCreated(buildMessage("message-2", "conversation-1"));
            return null;
        });

        ArgumentCaptor<String> initialCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(tenantSession, Mockito.times(2)).sendSync(initialCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        String latestCursor = String.valueOf(readEvent(initialCaptor.getAllValues().get(1)).get("cursor"));

        Mockito.clearInvocations(tenantSession);

        long futureCursor = Long.parseLong(latestCursor) + 1;
        var replayResult = eventPublisher.replaySince("tenant-1", Long.toString(futureCursor), tenantSession);

        assertTrue(replayResult.resyncRequired());
        assertEquals(0, replayResult.replayedCount());
        Mockito.verify(tenantSession, Mockito.never()).sendSync(Mockito.anyString(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
    }

    @Test
    void publishSidebarReadyShouldCarryMetadataOnly() throws Exception {
        InboxSidebarSnapshot snapshot = new InboxSidebarSnapshot();
        snapshot.setTenantId("tenant-1");
        snapshot.setConversationKey("conversation-1");
        snapshot.setClaimState(InboxSidebarClaimState.CLAIMED);
        snapshot.setInsightStatus(InboxSidebarInsightState.READY);
        snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.PENDING);
        snapshot.setInsightRevisionKey("insight-rev-1");
        snapshot.setSuggestionRevisionKey("suggestion-rev-1");
        snapshot.setGeneratedAt(1_750_000_000_000L);
        snapshot.setInsightJson("{\"summary\":\"hidden\"}");
        snapshot.setSuggestedRepliesJson("[{\"text\":\"hidden\"}]");

        eventPublisher.publishSidebarReady("tenant-1", snapshot);

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(tenantSession).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> event = objectMapper.readValue(rawMessageCaptor.getValue(), Map.class);
        assertEquals("sidebar_ready", event.get("eventType"));
        Map<?, ?> payload = (Map<?, ?>) event.get("payload");
        assertEquals(
            java.util.Set.of("conversationKey", "insightStatus", "suggestionStatus", "insightRevisionKey", "suggestionRevisionKey", "generatedAt"),
            payload.keySet()
        );
        assertTrue(!payload.containsKey("profile"));
        assertTrue(!payload.containsKey("insight"));
        assertTrue(!payload.containsKey("suggestedReplies"));
    }

    private Map<?, ?> readEvent(String rawEvent) {
        try {
            return objectMapper.readValue(rawEvent, Map.class);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private ChatMessage buildMessage(String id, String conversationKey) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setConversationKey(conversationKey);
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(ChatSenderRole.CUSTOMER);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(id);
        message.setOccurredAt(1743128000000L);
        return message;
    }
}
