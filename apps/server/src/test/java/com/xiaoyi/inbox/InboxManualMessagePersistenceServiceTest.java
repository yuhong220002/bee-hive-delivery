package com.xiaoyi.inbox;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxSendAttempt;
import com.xiaoyi.inbox.entity.InboxSendAttemptStatus;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.repository.InboxSendAttemptRepository;
import com.xiaoyi.inbox.service.InboxManualMessagePersistenceService;
import com.xiaoyi.inbox.service.InboxProjectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InboxManualMessagePersistenceServiceTest {
    private TenantContextAccessor tenantContextAccessor;
    private InboxSendAttemptRepository inboxSendAttemptRepository;
    private ChatMessageService chatMessageService;
    private InboxProjectionService inboxProjectionService;
    private InboxManualMessagePersistenceService service;

    @BeforeEach
    void setUp() {
        tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        inboxSendAttemptRepository = Mockito.mock(InboxSendAttemptRepository.class);
        chatMessageService = Mockito.mock(ChatMessageService.class);
        inboxProjectionService = Mockito.mock(InboxProjectionService.class);
        Mockito.when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        service = new InboxManualMessagePersistenceService(
            tenantContextAccessor,
            inboxSendAttemptRepository,
            chatMessageService,
            inboxProjectionService
        );
    }

    @Test
    void completeSuccessfulSendShouldPersistFormalMessageFactAndFinalAttemptInSingleStep() {
        InboxSendAttempt attempt = buildAttempt();
        InboxConversation conversation = buildConversation();
        ChatMessage savedMessage = buildMessage();
        InboxConversation projectedConversation = buildConversation();

        Mockito.when(inboxSendAttemptRepository.findByIdAndTenantId("attempt-1", "tenant-1"))
            .thenReturn(Optional.of(attempt));
        Mockito.when(chatMessageService.storeOutboundAgentMessage(Mockito.any())).thenReturn(savedMessage);
        Mockito.when(inboxProjectionService.projectMessageWithoutPublish(savedMessage, null, "chat-1", "bot-1", false))
            .thenReturn(projectedConversation);
        Mockito.when(inboxSendAttemptRepository.update(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));

        InboxManualMessagePersistenceService.LocalPersistenceResult result = service.completeSuccessfulSend(
            "attempt-1",
            conversation,
            "admin",
            "hello",
            "req-1",
            1743128000000L
        );

        assertEquals(InboxSendAttemptStatus.SENT, result.attempt().getStatus());
        assertEquals("req-1", result.attempt().getProviderRequestId());
        assertEquals(1743128000000L, result.attempt().getAcceptedAt());
        assertEquals("chat-msg-1", result.attempt().getChatMessageId());
        assertEquals(1743128000000L, result.attempt().getSentAt());
        assertEquals("chat-msg-1", result.chatMessage().getId());
        assertEquals(projectedConversation, result.conversation());

        InOrder inOrder = Mockito.inOrder(inboxSendAttemptRepository, chatMessageService, inboxProjectionService);
        inOrder.verify(inboxSendAttemptRepository).findByIdAndTenantId("attempt-1", "tenant-1");
        inOrder.verify(chatMessageService).storeOutboundAgentMessage(Mockito.argThat(command ->
            command.providerMessageId() == null
                && "conversation-1".equals(command.conversationKey())
                && "customer-1".equals(command.customerKey())
                && "admin".equals(command.senderName())
                && "hello".equals(command.textContent())
                && Long.valueOf(1743128000000L).equals(command.occurredAt())
        ));
        inOrder.verify(inboxProjectionService).projectMessageWithoutPublish(savedMessage, null, "chat-1", "bot-1", false);
        inOrder.verify(inboxSendAttemptRepository).update(Mockito.argThat(updated ->
            updated.getStatus() == InboxSendAttemptStatus.SENT
                && "req-1".equals(updated.getProviderRequestId())
                && "chat-msg-1".equals(updated.getChatMessageId())
        ));
    }

    @Test
    void completeSuccessfulSendShouldStopBeforeFinalAttemptUpdateWhenProjectionFails() {
        InboxSendAttempt attempt = buildAttempt();
        InboxConversation conversation = buildConversation();
        ChatMessage savedMessage = buildMessage();

        Mockito.when(inboxSendAttemptRepository.findByIdAndTenantId("attempt-1", "tenant-1"))
            .thenReturn(Optional.of(attempt));
        Mockito.when(chatMessageService.storeOutboundAgentMessage(Mockito.any())).thenReturn(savedMessage);
        Mockito.when(inboxProjectionService.projectMessageWithoutPublish(savedMessage, null, "chat-1", "bot-1", false))
            .thenThrow(new RuntimeException("projection down"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.completeSuccessfulSend(
            "attempt-1",
            conversation,
            "admin",
            "hello",
            "req-1",
            1743128000000L
        ));

        assertEquals("projection down", exception.getMessage());
        Mockito.verify(inboxSendAttemptRepository, Mockito.never()).update(Mockito.any());
    }

    private InboxSendAttempt buildAttempt() {
        InboxSendAttempt attempt = new InboxSendAttempt();
        attempt.setId("attempt-1");
        attempt.setConversationKey("conversation-1");
        attempt.setCustomerKey("customer-1");
        attempt.setOperatorId("admin");
        attempt.setIdempotencyKey("key-1");
        attempt.setTextContent("hello");
        attempt.setStatus(InboxSendAttemptStatus.PENDING);
        return attempt;
    }

    private InboxConversation buildConversation() {
        InboxConversation conversation = new InboxConversation();
        conversation.setId("conversation-id");
        conversation.setConversationKey("conversation-1");
        conversation.setCustomerKey("customer-1");
        conversation.setChatId("chat-1");
        conversation.setBotId("bot-1");
        conversation.setConversationType(InboxConversationType.PRIVATE);
        conversation.setServiceMode(InboxServiceMode.MANUAL);
        return conversation;
    }

    private ChatMessage buildMessage() {
        ChatMessage message = new ChatMessage();
        message.setId("chat-msg-1");
        message.setConversationKey("conversation-1");
        message.setCustomerKey("customer-1");
        message.setDirection(ChatMessageDirection.OUTBOUND);
        message.setSenderRole(ChatSenderRole.AGENT);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent("hello");
        message.setOccurredAt(1743128000000L);
        return message;
    }
}
