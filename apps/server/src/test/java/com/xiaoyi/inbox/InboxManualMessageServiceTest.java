package com.xiaoyi.inbox;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.chat.repository.ChatParticipantRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.dto.InboxSendAttemptResponse;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxSendAttempt;
import com.xiaoyi.inbox.entity.InboxSendAttemptStatus;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.exception.InboxConversationRebuildInProgressException;
import com.xiaoyi.inbox.repository.InboxConversationRepository;
import com.xiaoyi.inbox.repository.InboxSendAttemptRepository;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxManualMessagePersistenceService;
import com.xiaoyi.inbox.service.InboxManualMessageService;
import com.xiaoyi.inbox.websocket.InboxMessagesWebSocketEventPublisher;
import com.xiaoyi.juzi.service.JuziMessageService;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;

class InboxManualMessageServiceTest {
    private TenantContextAccessor tenantContextAccessor;
    private InboxConversationRepository inboxConversationRepository;
    private InboxSendAttemptRepository inboxSendAttemptRepository;
    private ChatParticipantRepository chatParticipantRepository;
    private ChatMessageRepository chatMessageRepository;
    private JuziWecomAccountBindingService juziWecomAccountBindingService;
    private JuziMessageService juziMessageService;
    private InboxManualMessagePersistenceService inboxManualMessagePersistenceService;
    private InboxMessagesWebSocketEventPublisher inboxMessagesWebSocketEventPublisher;
    private InboxManualMessageService service;

    @BeforeEach
    void setUp() {
        tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        inboxConversationRepository = Mockito.mock(InboxConversationRepository.class);
        inboxSendAttemptRepository = Mockito.mock(InboxSendAttemptRepository.class);
        chatParticipantRepository = Mockito.mock(ChatParticipantRepository.class);
        chatMessageRepository = Mockito.mock(ChatMessageRepository.class);
        juziWecomAccountBindingService = Mockito.mock(JuziWecomAccountBindingService.class);
        juziMessageService = Mockito.mock(JuziMessageService.class);
        inboxManualMessagePersistenceService = Mockito.mock(InboxManualMessagePersistenceService.class);
        inboxMessagesWebSocketEventPublisher = Mockito.mock(InboxMessagesWebSocketEventPublisher.class);
        Mockito.when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        service = new InboxManualMessageService(
            tenantContextAccessor,
            inboxConversationRepository,
            inboxSendAttemptRepository,
            chatParticipantRepository,
            chatMessageRepository,
            juziWecomAccountBindingService,
            juziMessageService,
            inboxManualMessagePersistenceService,
            inboxMessagesWebSocketEventPublisher
        );
    }

    @Test
    void sendTextShouldReturnExistingAttemptWhenIdempotencyKeyRepeated() {
        InboxSendAttempt existing = buildAttempt();
        Mockito.when(inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId("conversation-1", "key-1", "tenant-1"))
            .thenReturn(Optional.of(existing));

        InboxSendAttemptResponse response = service.sendText("conversation-1", "admin", "key-1", "hello");

        assertEquals("attempt-1", response.attemptId());
        Mockito.verifyNoInteractions(juziMessageService);
    }

    @Test
    void sendTextShouldSurfaceAcceptedAttemptAsLocalPersistFailureInsteadOfSuccess() {
        InboxSendAttempt existing = buildAttempt();
        existing.setStatus(InboxSendAttemptStatus.ACCEPTED);
        existing.setProviderRequestId("req-1");
        Mockito.when(inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId("conversation-1", "key-1", "tenant-1"))
            .thenReturn(Optional.of(existing));

        InboxManualMessageService.InboxManualMessageSendException exception = assertThrows(
            InboxManualMessageService.InboxManualMessageSendException.class,
            () -> service.sendText("conversation-1", "admin", "key-1", "hello")
        );

        assertEquals("LOCAL_PERSIST_FAILED", exception.getErrorCode());
        assertEquals("消息已发送到句子，但本地写入失败，请联系管理员处理对账", exception.getMessage());
        Mockito.verifyNoInteractions(juziMessageService, inboxManualMessagePersistenceService);
    }

    @Test
    void sendTextShouldRejectAiModeConversation() {
        InboxConversation conversation = buildConversation();
        conversation.setServiceMode(InboxServiceMode.AI);
        Mockito.when(inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId("conversation-1", "key-1", "tenant-1"))
            .thenReturn(Optional.empty());
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(conversation));

        assertThrows(InboxConversationService.InboxConversationConflictException.class, () -> service.sendText("conversation-1", "admin", "key-1", "hello"));
    }

    @Test
    void sendTextShouldPersistFormalMessageFactExactlyOnceWhenJuziAndLocalPersistenceSucceed() {
        InboxConversation conversation = buildConversation();
        InboxSendAttempt pending = buildAttempt();
        pending.setStatus(InboxSendAttemptStatus.PENDING);
        Mockito.when(inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId("conversation-1", "key-1", "tenant-1"))
            .thenReturn(Optional.empty());
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(conversation));
        Mockito.when(juziWecomAccountBindingService.resolveBinding("tenant-1", "bot-1"))
            .thenReturn(Optional.of(new JuziWecomAccountBindingService.BindingTarget(
                "binding-1", "tenant-1", "bot-1", "wxid-1", "wecom-1", "bot-1", "token-1", null,
                com.xiaoyi.juzi.entity.JuziWecomAccountBinding.AccountStatus.ACTIVE
            )));
        Mockito.when(chatParticipantRepository.findByCustomerKeyAndTenantId("customer-1", "tenant-1"))
            .thenReturn(Optional.of(buildParticipant()));
        Mockito.when(inboxSendAttemptRepository.save(Mockito.any())).thenReturn(pending);
        Mockito.when(juziMessageService.sendMessageByWecomWithResult("wecom-1", "external-1", "hello", "token-1", "key-1"))
            .thenReturn(JuziMessageService.SendResult.success("req-1", "ok"));
        ChatMessage savedMessage = new ChatMessage();
        savedMessage.setId("chat-msg-1");
        savedMessage.setConversationKey("conversation-1");
        savedMessage.setCustomerKey("customer-1");
        savedMessage.setDirection(ChatMessageDirection.OUTBOUND);
        savedMessage.setSenderRole(ChatSenderRole.AGENT);
        savedMessage.setMessageType(ChatMessageType.TEXT);
        savedMessage.setTextContent("hello");
        savedMessage.setOccurredAt(1743128000000L);
        InboxConversation projectedConversation = buildConversation();
        InboxSendAttempt persistedAttempt = copyAttempt(pending);
        persistedAttempt.setStatus(InboxSendAttemptStatus.SENT);
        persistedAttempt.setProviderRequestId("req-1");
        persistedAttempt.setAcceptedAt(1743128000000L);
        persistedAttempt.setChatMessageId("chat-msg-1");
        persistedAttempt.setSentAt(1743128000000L);
        Mockito.when(inboxManualMessagePersistenceService.completeSuccessfulSend(
            Mockito.eq("attempt-1"),
            Mockito.eq(conversation),
            Mockito.eq("admin"),
            Mockito.eq("hello"),
            Mockito.eq("req-1"),
            Mockito.anyLong()
        )).thenReturn(new InboxManualMessagePersistenceService.LocalPersistenceResult(persistedAttempt, savedMessage, projectedConversation));

        InboxSendAttemptResponse response = service.sendText("conversation-1", "admin", "key-1", "hello");

        assertEquals(InboxSendAttemptStatus.SENT, response.status());
        assertEquals("req-1", response.providerRequestId());
        assertEquals("chat-msg-1", response.chatMessageId());
        assertNull(response.failureCode());
        assertNull(response.failureMessage());

        InOrder inOrder = Mockito.inOrder(
            inboxSendAttemptRepository,
            juziMessageService,
            inboxManualMessagePersistenceService,
            inboxMessagesWebSocketEventPublisher
        );
        inOrder.verify(inboxSendAttemptRepository).save(Mockito.any(InboxSendAttempt.class));
        inOrder.verify(juziMessageService).sendMessageByWecomWithResult("wecom-1", "external-1", "hello", "token-1", "key-1");
        inOrder.verify(inboxManualMessagePersistenceService).completeSuccessfulSend(
            Mockito.eq("attempt-1"),
            Mockito.eq(conversation),
            Mockito.eq("admin"),
            Mockito.eq("hello"),
            Mockito.eq("req-1"),
            Mockito.anyLong()
        );
        inOrder.verify(inboxMessagesWebSocketEventPublisher).publishMessageCreated(Mockito.eq(savedMessage));
        inOrder.verify(inboxMessagesWebSocketEventPublisher).publishConversationUpdated(Mockito.eq(projectedConversation));
        inOrder.verify(inboxMessagesWebSocketEventPublisher).publishSendStatusChanged(Mockito.any(InboxSendAttempt.class));

        Mockito.verify(inboxManualMessagePersistenceService, Mockito.times(1)).completeSuccessfulSend(
            Mockito.eq("attempt-1"),
            Mockito.eq(conversation),
            Mockito.eq("admin"),
            Mockito.eq("hello"),
            Mockito.eq("req-1"),
            Mockito.anyLong()
        );
    }

    @Test
    void sendTextShouldMarkAttemptFailedWithoutPersistingFormalMessageFactWhenJuziRejects() {
        InboxConversation conversation = buildConversation();
        InboxSendAttempt pending = buildAttempt();
        pending.setStatus(InboxSendAttemptStatus.PENDING);

        Mockito.when(inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId("conversation-1", "key-1", "tenant-1"))
            .thenReturn(Optional.empty());
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(conversation));
        Mockito.when(juziWecomAccountBindingService.resolveBinding("tenant-1", "bot-1"))
            .thenReturn(Optional.of(new JuziWecomAccountBindingService.BindingTarget(
                "binding-1", "tenant-1", "bot-1", "wxid-1", "wecom-1", "bot-1", "token-1", null,
                com.xiaoyi.juzi.entity.JuziWecomAccountBinding.AccountStatus.ACTIVE
            )));
        Mockito.when(chatParticipantRepository.findByCustomerKeyAndTenantId("customer-1", "tenant-1"))
            .thenReturn(Optional.of(buildParticipant()));
        Mockito.when(inboxSendAttemptRepository.save(Mockito.any())).thenReturn(pending);
        Mockito.when(juziMessageService.sendMessageByWecomWithResult("wecom-1", "external-1", "hello", "token-1", "key-1"))
            .thenReturn(JuziMessageService.SendResult.error("500", "downstream error", null));
        Mockito.when(inboxSendAttemptRepository.update(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));

        InboxManualMessageService.InboxManualMessageSendException exception = assertThrows(InboxManualMessageService.InboxManualMessageSendException.class, () ->
            service.sendText("conversation-1", "admin", "key-1", "hello")
        );

        assertEquals("500", exception.getErrorCode());
        assertEquals("downstream error", exception.getMessage());
        assertEquals(InboxSendAttemptStatus.FAILED, pending.getStatus());
        assertEquals("500", pending.getFailureCode());
        assertEquals("downstream error", pending.getFailureMessage());
        assertNull(pending.getChatMessageId());

        Mockito.verifyNoInteractions(inboxManualMessagePersistenceService);
        Mockito.verify(inboxSendAttemptRepository).save(Mockito.any(InboxSendAttempt.class));
        Mockito.verify(inboxSendAttemptRepository, Mockito.times(1)).update(Mockito.argThat(attempt ->
            attempt.getStatus() == InboxSendAttemptStatus.FAILED
                && "500".equals(attempt.getFailureCode())
                && "downstream error".equals(attempt.getFailureMessage())
                && attempt.getChatMessageId() == null
        ));
        Mockito.verify(inboxMessagesWebSocketEventPublisher).publishSendStatusChanged(Mockito.argThat(attempt ->
            attempt.getStatus() == InboxSendAttemptStatus.FAILED
                && "500".equals(attempt.getFailureCode())
                && "downstream error".equals(attempt.getFailureMessage())
                && attempt.getChatMessageId() == null
        ));
    }

    @Test
    void sendTextShouldFailDeterministicallyWithoutProjectionWhenLocalPersistenceFailsAfterJuziSuccess() {
        InboxConversation conversation = buildConversation();
        InboxSendAttempt pending = buildAttempt();
        pending.setStatus(InboxSendAttemptStatus.PENDING);
        List<InboxSendAttempt> updatedAttempts = new ArrayList<>();
        List<InboxSendAttempt> publishedAttempts = new ArrayList<>();

        Mockito.when(inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId("conversation-1", "key-1", "tenant-1"))
            .thenReturn(Optional.empty());
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(conversation));
        Mockito.when(juziWecomAccountBindingService.resolveBinding("tenant-1", "bot-1"))
            .thenReturn(Optional.of(new JuziWecomAccountBindingService.BindingTarget(
                "binding-1", "tenant-1", "bot-1", "wxid-1", "wecom-1", "bot-1", "token-1", null,
                com.xiaoyi.juzi.entity.JuziWecomAccountBinding.AccountStatus.ACTIVE
            )));
        Mockito.when(chatParticipantRepository.findByCustomerKeyAndTenantId("customer-1", "tenant-1"))
            .thenReturn(Optional.of(buildParticipant()));
        Mockito.when(inboxSendAttemptRepository.save(Mockito.any())).thenReturn(pending);
        Mockito.when(juziMessageService.sendMessageByWecomWithResult("wecom-1", "external-1", "hello", "token-1", "key-1"))
            .thenReturn(JuziMessageService.SendResult.success("req-1", "ok"));
        Mockito.when(inboxManualMessagePersistenceService.completeSuccessfulSend(
            Mockito.eq("attempt-1"),
            Mockito.eq(conversation),
            Mockito.eq("admin"),
            Mockito.eq("hello"),
            Mockito.eq("req-1"),
            Mockito.anyLong()
        ))
            .thenThrow(new RuntimeException("db down"));
        Mockito.when(inboxSendAttemptRepository.update(Mockito.any())).thenAnswer(invocation -> {
            InboxSendAttempt attempt = invocation.getArgument(0);
            updatedAttempts.add(copyAttempt(attempt));
            return attempt;
        });
        Mockito.doAnswer(invocation -> {
            InboxSendAttempt attempt = invocation.getArgument(0);
            publishedAttempts.add(copyAttempt(attempt));
            return null;
        }).when(inboxMessagesWebSocketEventPublisher).publishSendStatusChanged(Mockito.any());

        InboxManualMessageService.InboxManualMessageSendException exception = assertThrows(InboxManualMessageService.InboxManualMessageSendException.class, () ->
            service.sendText("conversation-1", "admin", "key-1", "hello")
        );

        assertEquals("LOCAL_PERSIST_FAILED", exception.getErrorCode());
        assertEquals("消息已发送到句子，但本地写入失败，请联系管理员处理对账", exception.getMessage());
        assertEquals(InboxSendAttemptStatus.FAILED, pending.getStatus());
        assertEquals("req-1", pending.getProviderRequestId());
        assertEquals("LOCAL_PERSIST_FAILED", pending.getFailureCode());
        assertEquals("db down", pending.getFailureMessage());
        assertNull(pending.getChatMessageId());
        assertNull(pending.getSentAt());

        InOrder inOrder = Mockito.inOrder(
            inboxSendAttemptRepository,
            juziMessageService,
            inboxManualMessagePersistenceService,
            inboxMessagesWebSocketEventPublisher
        );
        inOrder.verify(inboxSendAttemptRepository).save(Mockito.any(InboxSendAttempt.class));
        inOrder.verify(juziMessageService).sendMessageByWecomWithResult("wecom-1", "external-1", "hello", "token-1", "key-1");
        inOrder.verify(inboxManualMessagePersistenceService).completeSuccessfulSend(
            Mockito.eq("attempt-1"),
            Mockito.eq(conversation),
            Mockito.eq("admin"),
            Mockito.eq("hello"),
            Mockito.eq("req-1"),
            Mockito.anyLong()
        );
        inOrder.verify(inboxSendAttemptRepository).update(Mockito.any(InboxSendAttempt.class));
        inOrder.verify(inboxMessagesWebSocketEventPublisher).publishSendStatusChanged(Mockito.any(InboxSendAttempt.class));

        Mockito.verify(inboxManualMessagePersistenceService, Mockito.times(1)).completeSuccessfulSend(
            Mockito.eq("attempt-1"),
            Mockito.eq(conversation),
            Mockito.eq("admin"),
            Mockito.eq("hello"),
            Mockito.eq("req-1"),
            Mockito.anyLong()
        );
        Mockito.verify(inboxMessagesWebSocketEventPublisher, Mockito.never()).publishMessageCreated(Mockito.any(ChatMessage.class));
        Mockito.verify(inboxMessagesWebSocketEventPublisher, Mockito.never()).publishConversationUpdated(Mockito.any(InboxConversation.class));
        assertEquals(1, updatedAttempts.size());
        assertEquals(InboxSendAttemptStatus.FAILED, updatedAttempts.get(0).getStatus());
        assertEquals("req-1", updatedAttempts.get(0).getProviderRequestId());
        assertEquals("LOCAL_PERSIST_FAILED", updatedAttempts.get(0).getFailureCode());
        assertEquals("db down", updatedAttempts.get(0).getFailureMessage());
        assertNull(updatedAttempts.get(0).getChatMessageId());
        assertEquals(1, publishedAttempts.size());
        assertEquals(InboxSendAttemptStatus.FAILED, publishedAttempts.get(0).getStatus());
        assertEquals("LOCAL_PERSIST_FAILED", publishedAttempts.get(0).getFailureCode());
        assertNull(publishedAttempts.get(0).getChatMessageId());
    }

    @Test
    void handleSendResultShouldIgnoreFailureCallbackForAcceptedAttempt() {
        InboxSendAttempt attempt = buildAttempt();
        attempt.setStatus(InboxSendAttemptStatus.ACCEPTED);
        attempt.setProviderRequestId("req-1");

        Mockito.when(inboxSendAttemptRepository.findByProviderRequestIdAndTenantId("req-1", "tenant-1")).thenReturn(Optional.of(attempt));

        service.handleSendResult("tenant-1", "req-1", null, false, "DELIVERY_FAILED", "渠道最终发送失败", 1743129000000L);

        assertEquals(InboxSendAttemptStatus.ACCEPTED, attempt.getStatus());
        assertNull(attempt.getFailureCode());
        assertNull(attempt.getFailureMessage());
        Mockito.verify(inboxSendAttemptRepository, Mockito.never()).update(Mockito.any());
        Mockito.verifyNoInteractions(chatMessageRepository, inboxMessagesWebSocketEventPublisher);
    }

    @Test
    void handleSendResultShouldBackfillProviderMessageIdForSentAttempt() {
        InboxSendAttempt attempt = buildAttempt();
        attempt.setStatus(InboxSendAttemptStatus.SENT);
        attempt.setProviderRequestId("req-1");
        attempt.setChatMessageId("chat-msg-1");
        ChatMessage savedMessage = new ChatMessage();
        savedMessage.setId("chat-msg-1");
        savedMessage.setConversationKey("conversation-1");
        savedMessage.setCustomerKey("customer-1");
        savedMessage.setDirection(ChatMessageDirection.OUTBOUND);
        savedMessage.setSenderRole(ChatSenderRole.AGENT);
        savedMessage.setMessageType(ChatMessageType.TEXT);
        savedMessage.setTextContent("hello");
        savedMessage.setOccurredAt(1743129000000L);

        Mockito.when(inboxSendAttemptRepository.findByProviderRequestIdAndTenantId("req-1", "tenant-1")).thenReturn(Optional.of(attempt));
        Mockito.when(inboxSendAttemptRepository.update(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));
        Mockito.when(chatMessageRepository.findByIdAndTenantId("chat-msg-1", "tenant-1")).thenReturn(Optional.of(savedMessage));

        service.handleSendResult("tenant-1", "req-1", "provider-msg-1", true, null, null, 1743129000000L);

        Mockito.verify(chatMessageRepository).update(Mockito.argThat(message -> "provider-msg-1".equals(message.getProviderMessageId())));
        Mockito.verify(inboxMessagesWebSocketEventPublisher).publishSendStatusChanged(Mockito.argThat(updated -> "provider-msg-1".equals(updated.getProviderMessageId())));
        assertEquals(InboxSendAttemptStatus.SENT, attempt.getStatus());
        assertEquals("provider-msg-1", attempt.getProviderMessageId());
    }

    @Test
    void handleSendResultShouldIgnoreFailureCallbackForAlreadySentAttempt() {
        InboxSendAttempt attempt = buildAttempt();
        attempt.setStatus(InboxSendAttemptStatus.SENT);
        attempt.setProviderRequestId("req-1");
        attempt.setChatMessageId("chat-msg-1");
        attempt.setProviderMessageId(null);

        Mockito.when(inboxSendAttemptRepository.findByProviderRequestIdAndTenantId("req-1", "tenant-1")).thenReturn(Optional.of(attempt));
        Mockito.when(inboxSendAttemptRepository.update(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.handleSendResult("tenant-1", "req-1", null, false, "DELIVERY_FAILED", "渠道最终发送失败", 1743129000000L);

        assertEquals(InboxSendAttemptStatus.SENT, attempt.getStatus());
        assertNull(attempt.getFailureCode());
        assertNull(attempt.getFailureMessage());
        assertNull(attempt.getProviderMessageId());
        Mockito.verify(inboxSendAttemptRepository, Mockito.never()).update(Mockito.any());
        Mockito.verifyNoInteractions(chatMessageRepository, inboxMessagesWebSocketEventPublisher);
    }

    @Test
    void sendTextShouldRejectRebuildingConversation() {
        InboxConversation conversation = buildConversation();
        conversation.setProjectionUpdatedAt(-1L);
        Mockito.when(inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId("conversation-1", "key-1", "tenant-1"))
            .thenReturn(Optional.empty());
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(conversation));

        assertThrows(InboxConversationRebuildInProgressException.class, () -> service.sendText("conversation-1", "admin", "key-1", "hello"));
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
        conversation.setProjectionUpdatedAt(1L);
        return conversation;
    }

    private InboxSendAttempt buildAttempt() {
        InboxSendAttempt attempt = new InboxSendAttempt();
        attempt.setId("attempt-1");
        attempt.setConversationKey("conversation-1");
        attempt.setCustomerKey("customer-1");
        attempt.setOperatorId("admin");
        attempt.setIdempotencyKey("key-1");
        attempt.setTextContent("hello");
        attempt.setStatus(InboxSendAttemptStatus.SENT);
        return attempt;
    }

    private ChatParticipant buildParticipant() {
        ChatParticipant participant = new ChatParticipant();
        participant.setCustomerKey("customer-1");
        participant.setExternalUserId("external-1");
        return participant;
    }

    private InboxSendAttempt copyAttempt(InboxSendAttempt source) {
        InboxSendAttempt copy = new InboxSendAttempt();
        copy.setId(source.getId());
        copy.setConversationKey(source.getConversationKey());
        copy.setCustomerKey(source.getCustomerKey());
        copy.setOperatorId(source.getOperatorId());
        copy.setIdempotencyKey(source.getIdempotencyKey());
        copy.setTextContent(source.getTextContent());
        copy.setStatus(source.getStatus());
        copy.setProviderRequestId(source.getProviderRequestId());
        copy.setProviderMessageId(source.getProviderMessageId());
        copy.setChatMessageId(source.getChatMessageId());
        copy.setFailureCode(source.getFailureCode());
        copy.setFailureMessage(source.getFailureMessage());
        copy.setAcceptedAt(source.getAcceptedAt());
        copy.setSentAt(source.getSentAt());
        return copy;
    }
}
