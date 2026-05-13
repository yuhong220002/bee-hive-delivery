package com.xiaoyi.inbox;

import com.xiaoyi.inbox.controller.InboxConversationController;
import com.xiaoyi.inbox.config.InboxAccessGuard;
import com.xiaoyi.inbox.dto.ChatMessageListResponse;
import com.xiaoyi.inbox.dto.ChatMessageResponse;
import com.xiaoyi.inbox.dto.InboxBlacklistRequest;
import com.xiaoyi.inbox.dto.InboxConversationResponse;
import com.xiaoyi.inbox.dto.InboxPinRequest;
import com.xiaoyi.inbox.dto.InboxSendAttemptResponse;
import com.xiaoyi.inbox.dto.InboxSendMessageRequest;
import com.xiaoyi.inbox.dto.InboxStateReasonRequest;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.exception.InboxConversationRebuildInProgressException;
import com.xiaoyi.inbox.service.InboxManualMessageService;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxConversationService.InboxConversationConflictException;
import com.xiaoyi.inbox.service.InboxCustomerProfileService;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.http.HttpStatus;
import io.micronaut.security.authentication.Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class InboxConversationControllerTest {
    private InboxAccessGuard inboxAccessGuard;
    private InboxConversationService inboxConversationService;
    private InboxCustomerProfileService inboxCustomerProfileService;
    private InboxManualMessageService inboxManualMessageService;
    private InboxConversationController controller;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        inboxAccessGuard = Mockito.mock(InboxAccessGuard.class);
        inboxConversationService = Mockito.mock(InboxConversationService.class);
        inboxCustomerProfileService = Mockito.mock(InboxCustomerProfileService.class);
        inboxManualMessageService = Mockito.mock(InboxManualMessageService.class);
        Mockito.when(inboxAccessGuard.isInboxEnabled()).thenReturn(true);
        Mockito.when(inboxAccessGuard.isWriteEnabled()).thenReturn(true);
        controller = new InboxConversationController(inboxAccessGuard, inboxConversationService, inboxCustomerProfileService, inboxManualMessageService);
        authentication = Authentication.build("admin", Map.of());
    }

    @Test
    void detailShouldReturn404WhenConversationMissing() {
        var response = controller.detail("missing");
        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
    }

    @Test
    void listShouldReturn503WhenInboxDisabled() {
        Mockito.when(inboxAccessGuard.isInboxEnabled()).thenReturn(false);

        var response = controller.list(
            0,
            20,
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty()
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatus());
        assertEquals(503, response.body().getCode());
    }

    @Test
    void listShouldStillWorkWhenWriteDisabled() {
        Mockito.when(inboxAccessGuard.isWriteEnabled()).thenReturn(false);
        InboxConversation conversation = buildConversation();
        Mockito.when(inboxConversationService.list(0, 20, null, null, null, null, null))
            .thenReturn(Page.of(List.of(conversation), Pageable.from(0, 20), 1L));

        var response = controller.list(
            0,
            20,
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty()
        );

        assertEquals(HttpStatus.OK, response.getStatus());
    }

    @Test
    void sendMessageShouldReturn503WhenWriteDisabled() {
        Mockito.when(inboxAccessGuard.isWriteEnabled()).thenReturn(false);

        var response = controller.sendMessage("conversation-1", "key-1", new InboxSendMessageRequest("hello"), authentication);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatus());
        assertEquals(503, response.body().getCode());
    }

    @Test
    void detailShouldIncludeRiskAndIntentFlagsInResponse() {
        InboxConversation conversation = buildConversation();
        Mockito.when(inboxConversationService.getByConversationKey("conversation-1")).thenReturn(conversation);

        var response = controller.detail("conversation-1");

        assertEquals(HttpStatus.OK, response.getStatus());
        InboxConversationResponse data = response.body().getData();
        assertEquals("[\"risk\"]", data.riskFlagsJson());
        assertEquals("[\"intent\"]", data.intentFlagsJson());
    }

    @Test
    void listShouldIncludeRiskAndIntentFlagsInResponse() {
        InboxConversation conversation = buildConversation();
        Mockito.when(inboxConversationService.list(0, 20, null, null, null, null, null))
            .thenReturn(Page.of(List.of(conversation), Pageable.from(0, 20), 1L));

        var response = controller.list(
            0,
            20,
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.empty()
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        InboxConversationResponse data = response.body().getData().getContent().getFirst();
        assertEquals("[\"risk\"]", data.riskFlagsJson());
        assertEquals("[\"intent\"]", data.intentFlagsJson());
    }

    @Test
    void listShouldForwardIntentAndRiskFilters() {
        Mockito.when(inboxConversationService.list(0, 20, null, null, true, true, "hello"))
            .thenReturn(Page.empty());

        var response = controller.list(
            0,
            20,
            java.util.Optional.empty(),
            java.util.Optional.empty(),
            java.util.Optional.of(true),
            java.util.Optional.of(true),
            java.util.Optional.of("hello")
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        Mockito.verify(inboxConversationService).list(0, 20, null, null, true, true, "hello");
    }

    @Test
    void messagesShouldReturn404WhenConversationMissing() {
        Mockito.when(inboxConversationService.listMessages("missing"))
            .thenThrow(new IllegalArgumentException("会话不存在"));

        var response = controller.messages("missing");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
        assertNotNull(response.body());
        assertEquals(404, response.body().getCode());
        assertEquals("会话不存在", response.body().getMessage());
    }

    @Test
    void messagesShouldWrapTimelineResponse() {
        ChatMessageListResponse timeline = new ChatMessageListResponse(
            List.of(new ChatMessageResponse(
                "msg-1",
                "conversation-1",
                ChatMessageDirection.INBOUND,
                ChatSenderRole.CUSTOMER,
                "客户A",
                ChatMessageType.TEXT,
                "hello",
                null,
                null,
                1743122000000L,
                false
            )),
            false
        );
        Mockito.when(inboxConversationService.listMessages("conversation-1")).thenReturn(timeline);

        var response = controller.messages("conversation-1");

        assertEquals(HttpStatus.OK, response.getStatus());
        assertNotNull(response.body());
        assertEquals(0, response.body().getCode());
        assertNotNull(response.body().getData());
        assertEquals(1, response.body().getData().items().size());
        assertFalse(response.body().getData().hasMore());
    }

    @Test
    void sendMessageShouldReturn400WhenBodyBlank() {
        var response = controller.sendMessage("conversation-1", "key-1", new InboxSendMessageRequest("  "), authentication);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
    }

    @Test
    void sendMessageShouldReturn200WhenSent() {
        Mockito.when(inboxManualMessageService.sendText("conversation-1", "admin", "key-1", "hello"))
            .thenReturn(new InboxSendAttemptResponse("attempt-1", "conversation-1", "key-1", com.xiaoyi.inbox.entity.InboxSendAttemptStatus.SENT, "req-1", null, "chat-1", null, null, 1743128000000L, 1743128000000L));

        var response = controller.sendMessage("conversation-1", "key-1", new InboxSendMessageRequest("hello"), authentication);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(0, response.body().getCode());
    }

    @Test
    void sendMessageShouldMapConflictTo409() {
        Mockito.when(inboxManualMessageService.sendText("conversation-1", "admin", "key-1", "hello"))
            .thenThrow(new InboxConversationConflictException("当前会话仍处于 AI 接管中，请先切换为人工接管"));

        var response = controller.sendMessage("conversation-1", "key-1", new InboxSendMessageRequest("hello"), authentication);

        assertEquals(HttpStatus.CONFLICT, response.getStatus());
    }

    @Test
    void pinShouldReturn400WhenPinnedMissing() {
        InboxPinRequest request = new InboxPinRequest();
        var response = controller.pin("conversation-1", request, authentication);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
    }

    @Test
    void blacklistShouldReturn400WhenFlagMissing() {
        InboxBlacklistRequest request = new InboxBlacklistRequest();
        var response = controller.blacklist("conversation-1", request, authentication);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
    }

    @Test
    void releaseShouldMapMissingConversationTo404() {
        Mockito.when(inboxConversationService.release("conversation-1", "admin", "释放")).thenThrow(new IllegalArgumentException("会话不存在"));
        InboxStateReasonRequest request = new InboxStateReasonRequest();
        request.setReason("释放");
        var response = controller.release("conversation-1", request, authentication);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
    }

    @Test
    void takeoverShouldMapConflictTo409() {
        Mockito.when(inboxConversationService.takeOver("conversation-1", "admin", null, null))
            .thenThrow(new InboxConversationConflictException("会话状态冲突，请刷新后重试"));

        var response = controller.takeOver("conversation-1", null, authentication);

        assertEquals(HttpStatus.CONFLICT, response.getStatus());
        assertEquals(409, response.body().getCode());
    }

    @Test
    void releaseShouldMapRebuildTo503() {
        Mockito.when(inboxConversationService.release("conversation-1", "admin", "释放"))
            .thenThrow(new InboxConversationRebuildInProgressException("会话状态恢复中，请稍后重试"));
        InboxStateReasonRequest request = new InboxStateReasonRequest();
        request.setReason("释放");

        var response = controller.release("conversation-1", request, authentication);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatus());
        assertEquals(503, response.body().getCode());
    }

    @Test
    void pinShouldMapConflictTo409() {
        InboxPinRequest request = new InboxPinRequest();
        request.setPinned(true);
        Mockito.when(inboxConversationService.setPinned("conversation-1", true, "admin", null))
            .thenThrow(new InboxConversationConflictException("会话状态冲突，请刷新后重试"));

        var response = controller.pin("conversation-1", request, authentication);

        assertEquals(HttpStatus.CONFLICT, response.getStatus());
        assertEquals(409, response.body().getCode());
    }

    @Test
    void blacklistShouldMapRebuildTo503() {
        InboxBlacklistRequest request = new InboxBlacklistRequest();
        request.setBlacklisted(true);
        Mockito.when(inboxConversationService.setBlacklisted("conversation-1", true, "admin", null))
            .thenThrow(new InboxConversationRebuildInProgressException("会话状态恢复中，请稍后重试"));

        var response = controller.blacklist("conversation-1", request, authentication);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatus());
        assertEquals(503, response.body().getCode());
    }

    @Test
    void markAsReadShouldMapRebuildInProgressTo503() {
        Mockito.when(inboxConversationService.markAsRead("conversation-1", "admin"))
            .thenThrow(new InboxConversationRebuildInProgressException("会话状态恢复中，请稍后重试"));

        var response = controller.markAsRead("conversation-1", authentication);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatus());
        assertNotNull(response.body());
        assertEquals(503, response.body().getCode());
    }

    @Test
    void rebuildShouldReturn503WhenWriteDisabled() {
        Mockito.when(inboxAccessGuard.isWriteEnabled()).thenReturn(false);

        var response = controller.rebuild("conversation-1", authentication);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatus());
        assertEquals(503, response.body().getCode());
    }

    @Test
    void rebuildShouldReturn200WhenSuccessful() {
        InboxConversation conversation = buildConversation();
        Mockito.when(inboxConversationService.rebuildConversation("conversation-1")).thenReturn(conversation);

        var response = controller.rebuild("conversation-1", authentication);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(0, response.body().getCode());
        assertEquals("conversation-1", response.body().getData().conversationKey());
    }

    @Test
    void rebuildShouldMapMissingConversationTo404() {
        Mockito.when(inboxConversationService.rebuildConversation("conversation-1"))
            .thenThrow(new IllegalArgumentException("会话不存在"));

        var response = controller.rebuild("conversation-1", authentication);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void rebuildShouldMapRebuildInProgressTo503() {
        Mockito.when(inboxConversationService.rebuildConversation("conversation-1"))
            .thenThrow(new InboxConversationRebuildInProgressException("会话状态恢复中，请稍后重试"));

        var response = controller.rebuild("conversation-1", authentication);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatus());
        assertEquals(503, response.body().getCode());
    }

    private InboxConversation buildConversation() {
        InboxConversation conversation = new InboxConversation();
        conversation.setId("id-1");
        conversation.setConversationKey("conversation-1");
        conversation.setCustomerKey("customer-1");
        conversation.setChatId("chat-1");
        conversation.setBotId("bot-1");
        conversation.setConversationType(InboxConversationType.PRIVATE);
        conversation.setTitle("title");
        conversation.setSubtitle("subtitle");
        conversation.setAvatar("avatar");
        conversation.setLastMessageId("msg-1");
        conversation.setLastMessageAt(1743120000000L);
        conversation.setLastMessagePreview("preview");
        conversation.setUnreadCount(2);
        conversation.setPinned(true);
        conversation.setServiceMode(InboxServiceMode.AI);
        conversation.setQueueType(InboxQueueType.AI_QUEUE);
        conversation.setRiskFlagsJson("[\"risk\"]");
        conversation.setIntentFlagsJson("[\"intent\"]");
        conversation.setAssignedAgentId("agent-1");
        conversation.setManualTakeoverUntil(1743130000000L);
        return conversation;
    }
}
