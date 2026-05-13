package com.xiaoyi.inbox.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.common.tenant.DefaultTenantContextAccessor;
import com.xiaoyi.inbox.config.InboxAccessGuard;
import com.xiaoyi.inbox.dto.InboxSendAttemptResponse;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxSendAttemptStatus;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.sidebar.InboxSidebarRealtimeService;
import io.micronaut.http.HttpStatus;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxManualMessageService;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.websocket.WebSocketSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InboxMessagesWebSocketCommandDispatcherTest {
    private InboxAccessGuard inboxAccessGuard;
    private InboxConversationService inboxConversationService;
    private InboxManualMessageService inboxManualMessageService;
    private InboxMessagesWebSocketEventPublisher eventPublisher;
    private InboxSidebarRealtimeService inboxSidebarRealtimeService;
    private InboxMessagesWebSocketCommandDispatcher dispatcher;
    private InboxMessagesWebSocketSessionContext context;
    private WebSocketSession session;

    @BeforeEach
    void setUp() {
        inboxAccessGuard = Mockito.mock(InboxAccessGuard.class);
        inboxConversationService = Mockito.mock(InboxConversationService.class);
        inboxManualMessageService = Mockito.mock(InboxManualMessageService.class);
        eventPublisher = Mockito.mock(InboxMessagesWebSocketEventPublisher.class);
        inboxSidebarRealtimeService = Mockito.mock(InboxSidebarRealtimeService.class);
        Mockito.when(inboxAccessGuard.isInboxEnabled()).thenReturn(true);
        Mockito.when(inboxAccessGuard.isWriteEnabled()).thenReturn(true);
        dispatcher = new InboxMessagesWebSocketCommandDispatcher(
            inboxConversationService,
            inboxManualMessageService,
            new DefaultTenantContextAccessor(),
            inboxAccessGuard,
            new InboxMessagesWebSocketSerializer(new ObjectMapper()),
            eventPublisher,
            inboxSidebarRealtimeService
        );
        session = Mockito.mock(WebSocketSession.class);
        Mockito.when(session.getId()).thenReturn("session-1");
        context = new InboxMessagesWebSocketSessionContext(session, System.currentTimeMillis(), System.currentTimeMillis() + 5000);
        context.authenticate("system", "operator-1", "admin", "jti-1", System.currentTimeMillis());
    }

    @Test
    void fetchConversationsShouldReuseConversationServiceAndReturnSuccessAck() {
        InboxConversation conversation = buildConversation();
        Mockito.when(inboxConversationService.list(0, 20, null, null, null, null, null))
            .thenReturn(Page.of(java.util.List.of(conversation), Pageable.from(0, 20), 1L));

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command("fetch_conversations", "cmd-1", null, Map.of("page", 0, "size", 20))
        );

        assertEquals(200, ack.status());
        assertEquals("success", ack.message());
        assertNull(ack.errorCode());
        Mockito.verify(inboxConversationService).list(0, 20, null, null, null, null, null);
    }

    @Test
    void fetchConversationsShouldReturn503WhenInboxDisabled() {
        Mockito.when(inboxAccessGuard.isInboxEnabled()).thenReturn(false);

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command("fetch_conversations", "cmd-disabled", null, Map.of("page", 0, "size", 20))
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE.getCode(), ack.status());
        assertEquals("INBOX_DISABLED", ack.errorCode());
        Mockito.verifyNoInteractions(inboxConversationService, inboxManualMessageService, eventPublisher);
    }

    @Test
    void markReadShouldUseBoundOperatorId() {
        InboxConversation conversation = buildConversation();
        Mockito.when(inboxConversationService.markAsRead("conversation-1", "operator-1")).thenReturn(conversation);

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command("mark_read", "cmd-2", null, Map.of("conversationKey", "conversation-1"))
        );

        assertEquals(200, ack.status());
        assertEquals("未读已清零", ack.message());
        Mockito.verify(inboxConversationService).markAsRead("conversation-1", "operator-1");
    }

    @Test
    void tenantOverrideShouldBeRejectedBeforeCallingService() {
        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command(
                "fetch_messages",
                "cmd-3",
                null,
                Map.of("conversationKey", "conversation-1", "tenantId", "other-tenant")
            )
        );

        assertEquals(400, ack.status());
        assertEquals("TENANT_OVERRIDE_FORBIDDEN", ack.errorCode());
        Mockito.verifyNoInteractions(inboxConversationService);
    }

    @Test
    void sendMessageShouldReuseManualMessageServiceAndReturnSuccessAck() {
        InboxSendAttemptResponse attempt = new InboxSendAttemptResponse(
            "attempt-1",
            "conversation-1",
            "idem-1",
            InboxSendAttemptStatus.SENT,
            "req-1",
            "provider-msg-1",
            "msg-1",
            null,
            null,
            1743128000000L,
            1743128000001L
        );
        Mockito.when(inboxManualMessageService.sendText("conversation-1", "operator-1", "idem-1", "hello"))
            .thenReturn(attempt);

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command(
                "send_message",
                "cmd-4",
                null,
                Map.of("conversationKey", "conversation-1", "idempotencyKey", "idem-1", "text", "hello")
            )
        );

        assertEquals(200, ack.status());
        assertEquals("消息发送成功", ack.message());
        Mockito.verify(inboxManualMessageService).sendText("conversation-1", "operator-1", "idem-1", "hello");
    }

    @Test
    void sendMessageShouldReturn503WhenWriteDisabled() {
        Mockito.when(inboxAccessGuard.isWriteEnabled()).thenReturn(false);

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command(
                "send_message",
                "cmd-write-disabled",
                null,
                Map.of("conversationKey", "conversation-1", "idempotencyKey", "idem-1", "text", "hello")
            )
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE.getCode(), ack.status());
        assertEquals("INBOX_WRITE_DISABLED", ack.errorCode());
        Mockito.verifyNoInteractions(inboxManualMessageService);
    }

    @Test
    void fetchConversationsShouldStillWorkWhenWriteDisabled() {
        Mockito.when(inboxAccessGuard.isWriteEnabled()).thenReturn(false);
        InboxConversation conversation = buildConversation();
        Mockito.when(inboxConversationService.list(0, 20, null, null, null, null, null))
            .thenReturn(Page.of(java.util.List.of(conversation), Pageable.from(0, 20), 1L));

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command("fetch_conversations", "cmd-read", null, Map.of("page", 0, "size", 20))
        );

        assertEquals(200, ack.status());
        Mockito.verify(inboxConversationService).list(0, 20, null, null, null, null, null);
    }

    @Test
    void sendMessageShouldRejectBlankTextBeforeCallingService() {
        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command(
                "send_message",
                "cmd-5",
                null,
                Map.of("conversationKey", "conversation-1", "idempotencyKey", "idem-1", "text", "   ")
            )
        );

        assertEquals(400, ack.status());
        assertEquals("INVALID_PAYLOAD", ack.errorCode());
        Mockito.verifyNoInteractions(inboxManualMessageService);
    }

    @Test
    void resumeShouldReplayBufferedEventsWhenCursorIsStillAvailable() {
        Mockito.when(eventPublisher.replaySince("system", "100", session))
            .thenReturn(new InboxMessagesWebSocketEventPublisher.ReplayResult(false, 2));

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command("resume", "cmd-resume", null, Map.of("cursor", "100"))
        );

        assertEquals(HttpStatus.OK.getCode(), ack.status());
        assertNull(ack.errorCode());
        Mockito.verify(eventPublisher).replaySince("system", "100", session);
    }

    @Test
    void resumeShouldRequireSnapshotFallbackWhenCursorExpires() {
        Mockito.when(eventPublisher.replaySince("system", "100", session))
            .thenReturn(InboxMessagesWebSocketEventPublisher.ReplayResult.requireResync());

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command("resume", "cmd-resume", null, Map.of("cursor", "100"))
        );

        assertEquals(HttpStatus.CONFLICT.getCode(), ack.status());
        assertEquals("RESYNC_REQUIRED", ack.errorCode());
    }

    private InboxConversation buildConversation() {
        InboxConversation conversation = new InboxConversation();
        conversation.setId("conversation-id");
        conversation.setConversationKey("conversation-1");
        conversation.setCustomerKey("customer-1");
        conversation.setChatId("chat-1");
        conversation.setBotId("bot-1");
        conversation.setConversationType(InboxConversationType.PRIVATE);
        conversation.setTitle("title");
        conversation.setSubtitle("subtitle");
        conversation.setAvatar("avatar");
        conversation.setUnreadCount(2);
        conversation.setPinned(false);
        conversation.setQueueType(InboxQueueType.AI_QUEUE);
        conversation.setServiceMode(InboxServiceMode.AI);
        conversation.setProjectionUpdatedAt(1L);
        return conversation;
    }
}
