package com.xiaoyi.inbox.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.common.tenant.DefaultTenantContextAccessor;
import com.xiaoyi.inbox.config.InboxAccessGuard;
import com.xiaoyi.inbox.sidebar.InboxSidebarClaimState;
import com.xiaoyi.inbox.sidebar.InboxSidebarInsightResponse;
import com.xiaoyi.inbox.sidebar.InboxSidebarInsightState;
import com.xiaoyi.inbox.sidebar.InboxSidebarProfileResponse;
import com.xiaoyi.inbox.sidebar.InboxSidebarRealtimeService;
import com.xiaoyi.inbox.sidebar.InboxSidebarSnapshotResponse;
import com.xiaoyi.inbox.sidebar.InboxSidebarStatusResponse;
import com.xiaoyi.inbox.sidebar.InboxSidebarSuggestedRepliesResponse;
import com.xiaoyi.inbox.sidebar.InboxSidebarSuggestedRepliesState;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxManualMessageService;
import io.micronaut.http.HttpStatus;
import io.micronaut.websocket.WebSocketSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InboxSidebarWebSocketCommandDispatcherTest {
    private InboxMessagesWebSocketCommandDispatcher dispatcher;
    private InboxSidebarRealtimeService inboxSidebarRealtimeService;
    private InboxAccessGuard inboxAccessGuard;
    private InboxMessagesWebSocketSessionContext context;

    @BeforeEach
    void setUp() {
        inboxSidebarRealtimeService = Mockito.mock(InboxSidebarRealtimeService.class);
        inboxAccessGuard = Mockito.mock(InboxAccessGuard.class);
        Mockito.when(inboxAccessGuard.isInboxEnabled()).thenReturn(true);
        Mockito.when(inboxAccessGuard.isWriteEnabled()).thenReturn(true);
        dispatcher = new InboxMessagesWebSocketCommandDispatcher(
            Mockito.mock(InboxConversationService.class),
            Mockito.mock(InboxManualMessageService.class),
            new DefaultTenantContextAccessor(),
            inboxAccessGuard,
            new InboxMessagesWebSocketSerializer(new ObjectMapper()),
            Mockito.mock(InboxMessagesWebSocketEventPublisher.class),
            inboxSidebarRealtimeService
        );
        WebSocketSession session = Mockito.mock(WebSocketSession.class);
        Mockito.when(session.getId()).thenReturn("session-sidebar");
        context = new InboxMessagesWebSocketSessionContext(session, System.currentTimeMillis(), System.currentTimeMillis() + 5_000L);
        context.authenticate("tenant-a", "operator-1", "admin", "jti-1", System.currentTimeMillis());
    }

    @Test
    void shouldReturnPendingSnapshotOnColdStartWithoutWaitingForGeneration() {
        InboxSidebarSnapshotResponse pendingSnapshot = snapshotResponse(
            InboxSidebarInsightState.PENDING,
            InboxSidebarSuggestedRepliesState.PENDING,
            "insight-rev-1",
            "suggestion-rev-1"
        );
        Mockito.when(inboxSidebarRealtimeService.fetchSnapshot("conversation-1")).thenReturn(pendingSnapshot);

        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command(
                "fetch_sidebar_snapshot",
                "cmd-sidebar-fetch",
                null,
                Map.of("conversationKey", "conversation-1")
            )
        );

        assertEquals(HttpStatus.OK.getCode(), ack.status());
        assertNull(ack.errorCode());
        InboxSidebarSnapshotResponse payload = (InboxSidebarSnapshotResponse) ack.payload();
        assertEquals(InboxSidebarInsightState.PENDING, payload.insight().state());
        assertEquals(InboxSidebarSuggestedRepliesState.PENDING, payload.suggestedReplies().state());
        Mockito.verify(inboxSidebarRealtimeService).fetchSnapshot("conversation-1");
    }

    @Test
    void shouldAllowManualRefreshAndSkipUnclaimedSuggestionRefresh() {
        InboxSidebarSnapshotResponse insightSnapshot = snapshotResponse(
            InboxSidebarInsightState.STALE,
            InboxSidebarSuggestedRepliesState.HIDDEN,
            "insight-rev-2",
            "suggestion-rev-2"
        );
        InboxSidebarSnapshotResponse hiddenSuggestionSnapshot = snapshotResponse(
            InboxSidebarInsightState.READY,
            InboxSidebarSuggestedRepliesState.HIDDEN,
            "insight-rev-2",
            "suggestion-rev-2"
        );
        Mockito.when(inboxSidebarRealtimeService.refreshInsight("conversation-1", "operator-1")).thenReturn(insightSnapshot);
        Mockito.when(inboxSidebarRealtimeService.refreshSuggestions("conversation-1", "operator-1")).thenReturn(hiddenSuggestionSnapshot);

        var refreshInsightAck = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command(
                "refresh_sidebar_insight",
                "cmd-refresh-insight",
                null,
                Map.of("conversationKey", "conversation-1", "reason", "manual_refresh")
            )
        );
        var refreshSuggestionsAck = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command(
                "refresh_sidebar_suggestions",
                "cmd-refresh-suggestions",
                null,
                Map.of("conversationKey", "conversation-1", "reason", "manual_refresh")
            )
        );

        assertEquals(HttpStatus.OK.getCode(), refreshInsightAck.status());
        assertEquals(HttpStatus.OK.getCode(), refreshSuggestionsAck.status());
        assertEquals("accepted", refreshSuggestionsAck.message());
        InboxSidebarSnapshotResponse payload = (InboxSidebarSnapshotResponse) refreshSuggestionsAck.payload();
        assertEquals(InboxSidebarSuggestedRepliesState.HIDDEN, payload.suggestedReplies().state());
        Mockito.verify(inboxSidebarRealtimeService).refreshInsight("conversation-1", "operator-1");
        Mockito.verify(inboxSidebarRealtimeService).refreshSuggestions("conversation-1", "operator-1");
    }

    @Test
    void shouldRejectSidebarRefreshWhenReasonIsNotManualRefresh() {
        var ack = dispatcher.dispatch(
            context,
            new InboxMessagesWebSocketProtocol.Command(
                "refresh_sidebar_insight",
                "cmd-refresh-invalid",
                null,
                Map.of("conversationKey", "conversation-1", "reason", "auto_refresh")
            )
        );

        assertEquals(HttpStatus.BAD_REQUEST.getCode(), ack.status());
        assertEquals("INVALID_PAYLOAD", ack.errorCode());
        Mockito.verifyNoInteractions(inboxSidebarRealtimeService);
    }

    private InboxSidebarSnapshotResponse snapshotResponse(
        InboxSidebarInsightState insightState,
        InboxSidebarSuggestedRepliesState suggestionState,
        String insightRevisionKey,
        String suggestionRevisionKey
    ) {
        return new InboxSidebarSnapshotResponse(
            new InboxSidebarProfileResponse("Amy", "avatar", "[\"VIP\"]", "vip", "neutral", "purchase", "decision", "active"),
            new InboxSidebarInsightResponse(insightState, insightState == InboxSidebarInsightState.PENDING ? null : "{\"summary\":\"ok\"}"),
            new InboxSidebarSuggestedRepliesResponse(suggestionState, suggestionState == InboxSidebarSuggestedRepliesState.HIDDEN ? null : "[]"),
            new InboxSidebarStatusResponse(
                "conversation-1",
                "customer-1",
                suggestionState == InboxSidebarSuggestedRepliesState.HIDDEN ? InboxSidebarClaimState.UNCLAIMED : InboxSidebarClaimState.CLAIMED,
                insightRevisionKey,
                suggestionRevisionKey,
                null,
                1_750_000_000_000L,
                1_750_000_000_100L,
                null
            )
        );
    }
}
