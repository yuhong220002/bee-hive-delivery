package com.xiaoyi.inbox;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.config.InboxAccessGuard;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.repository.InboxConversationRepository;
import com.xiaoyi.inbox.sidebar.InboxSidebarRealtimeService;
import com.xiaoyi.inbox.service.InboxCustomerProfileService;
import com.xiaoyi.inbox.service.InboxProjectionService;
import com.xiaoyi.inbox.websocket.InboxMessagesWebSocketEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InboxProjectionServiceTest {
    private static final String TENANT_ID = "tenant-1";
    private static final String CONVERSATION_KEY = "conversation-1";
    private static final String CUSTOMER_KEY = "customer-1";
    private static final long OCCURRED_AT = 1743128000000L;

    private InboxConversationRepository inboxConversationRepository;
    private InboxCustomerProfileService inboxCustomerProfileService;
    private TenantContextAccessor tenantContextAccessor;
    private InboxAccessGuard inboxAccessGuard;
    private InboxMessagesWebSocketEventPublisher inboxMessagesWebSocketEventPublisher;
    private InboxSidebarRealtimeService inboxSidebarRealtimeService;
    private InboxProjectionService service;

    @BeforeEach
    void setUp() {
        inboxConversationRepository = Mockito.mock(InboxConversationRepository.class);
        inboxCustomerProfileService = Mockito.mock(InboxCustomerProfileService.class);
        tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        inboxAccessGuard = Mockito.mock(InboxAccessGuard.class);
        inboxMessagesWebSocketEventPublisher = Mockito.mock(InboxMessagesWebSocketEventPublisher.class);
        inboxSidebarRealtimeService = Mockito.mock(InboxSidebarRealtimeService.class);
        Mockito.when(tenantContextAccessor.getRequiredTenantId()).thenReturn(TENANT_ID);
        Mockito.when(inboxAccessGuard.isGatingEnabled()).thenReturn(true);
        service = new InboxProjectionService(
            inboxConversationRepository,
            inboxCustomerProfileService,
            tenantContextAccessor,
            inboxAccessGuard,
            inboxMessagesWebSocketEventPublisher,
            () -> inboxSidebarRealtimeService
        );
    }

    @ParameterizedTest
    @MethodSource("substantiveMessageTypes")
    void projectMessageShouldIncrementUnreadForSubstantiveInboundCustomerMessages(ChatMessageType messageType) {
        InboxConversation existingConversation = existingConversation(3);
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId(CONVERSATION_KEY, TENANT_ID))
            .thenReturn(Optional.of(existingConversation));
        Mockito.when(inboxConversationRepository.update(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));

        InboxConversation projected = service.projectMessageWithoutPublish(
            buildMessage(ChatMessageDirection.INBOUND, ChatSenderRole.CUSTOMER, messageType, false),
            null,
            "chat-1",
            "bot-1",
            false
        );

        assertEquals(4, projected.getUnreadCount());
    }

    @Test
    void projectMessageShouldNotIncrementUnreadForAgentSender() {
        assertUnreadCountUnchanged(
            buildMessage(ChatMessageDirection.INBOUND, ChatSenderRole.AGENT, ChatMessageType.TEXT, false)
        );
    }

    @Test
    void projectMessageShouldNotIncrementUnreadForSystemSender() {
        assertUnreadCountUnchanged(
            buildMessage(ChatMessageDirection.INBOUND, ChatSenderRole.SYSTEM, ChatMessageType.TEXT, false)
        );
    }

    @Test
    void projectMessageShouldNotIncrementUnreadForRecallType() {
        assertUnreadCountUnchanged(
            buildMessage(ChatMessageDirection.INBOUND, ChatSenderRole.CUSTOMER, ChatMessageType.RECALL, false)
        );
    }

    @Test
    void projectMessageShouldNotIncrementUnreadForSystemType() {
        assertUnreadCountUnchanged(
            buildMessage(ChatMessageDirection.INBOUND, ChatSenderRole.CUSTOMER, ChatMessageType.SYSTEM, false)
        );
    }

    @Test
    void projectMessageShouldNotIncrementUnreadForRecalledMessage() {
        assertUnreadCountUnchanged(
            buildMessage(ChatMessageDirection.INBOUND, ChatSenderRole.CUSTOMER, ChatMessageType.TEXT, true)
        );
    }

    @Test
    void projectMessageShouldNotIncrementUnreadForOutboundMessage() {
        assertUnreadCountUnchanged(
            buildMessage(ChatMessageDirection.OUTBOUND, ChatSenderRole.CUSTOMER, ChatMessageType.TEXT, false)
        );
    }

    @Test
    void projectMessageShouldPublishMessageAndConversationEventsAfterProjection() {
        ChatMessage chatMessage = buildMessage(ChatMessageDirection.INBOUND, ChatSenderRole.CUSTOMER, ChatMessageType.TEXT, false);

        ChatParticipant participant = new ChatParticipant();
        participant.setDisplayName("张三");

        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId(CONVERSATION_KEY, TENANT_ID))
            .thenReturn(Optional.empty());
        Mockito.when(inboxConversationRepository.save(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));
        Mockito.when(inboxCustomerProfileService.upsertFromParticipant(participant))
            .thenReturn(new InboxCustomerProfileService.ProfileUpsertResult(null, true));

        InboxConversation savedConversation = service.projectMessage(chatMessage, participant, "chat-1", "bot-1", false);

        assertEquals(1, savedConversation.getUnreadCount());
        Mockito.verify(inboxMessagesWebSocketEventPublisher).publishMessageCreated(chatMessage);
        Mockito.verify(inboxMessagesWebSocketEventPublisher).publishConversationUpdated(savedConversation);
        Mockito.verify(inboxSidebarRealtimeService).onConversationProjected(chatMessage, savedConversation, true);
    }

    @Test
    void shouldDisableManualTakeoverGatingWhenSwitchIsOff() {
        Mockito.when(inboxAccessGuard.isGatingEnabled()).thenReturn(false);

        assertEquals(false, service.isManualTakeoverActive(CONVERSATION_KEY, System.currentTimeMillis()));
    }

    private void assertUnreadCountUnchanged(ChatMessage chatMessage) {
        InboxConversation existingConversation = existingConversation(3);
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId(CONVERSATION_KEY, TENANT_ID))
            .thenReturn(Optional.of(existingConversation));
        Mockito.when(inboxConversationRepository.update(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));

        InboxConversation projected = service.projectMessageWithoutPublish(chatMessage, null, "chat-1", "bot-1", false);

        assertEquals(3, projected.getUnreadCount());
    }

    private InboxConversation existingConversation(int unreadCount) {
        InboxConversation conversation = new InboxConversation();
        conversation.setId("conversation-row-1");
        conversation.setConversationKey(CONVERSATION_KEY);
        conversation.setCustomerKey(CUSTOMER_KEY);
        conversation.setUnreadCount(unreadCount);
        conversation.setLastMessageAt(OCCURRED_AT - 1);
        return conversation;
    }

    private ChatMessage buildMessage(ChatMessageDirection direction, ChatSenderRole senderRole, ChatMessageType messageType, boolean recalled) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setId("message-1");
        chatMessage.setConversationKey(CONVERSATION_KEY);
        chatMessage.setCustomerKey(CUSTOMER_KEY);
        chatMessage.setDirection(direction);
        chatMessage.setSenderRole(senderRole);
        chatMessage.setMessageType(messageType);
        chatMessage.setTextContent("hello");
        chatMessage.setOccurredAt(OCCURRED_AT);
        chatMessage.setRecalled(recalled);
        return chatMessage;
    }

    private static Stream<ChatMessageType> substantiveMessageTypes() {
        return Stream.of(
            ChatMessageType.TEXT,
            ChatMessageType.IMAGE,
            ChatMessageType.VOICE,
            ChatMessageType.VIDEO,
            ChatMessageType.LINK,
            ChatMessageType.UNKNOWN
        );
    }
}
