package com.xiaoyi.inbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.chat.repository.ChatParticipantRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationStateLog;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.exception.InboxConversationRebuildInProgressException;
import com.xiaoyi.inbox.repository.InboxConversationRepository;
import com.xiaoyi.inbox.repository.InboxConversationStateLogRepository;
import com.xiaoyi.inbox.sidebar.InboxSidebarRealtimeService;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxConversationService.InboxConversationConflictException;
import com.xiaoyi.inbox.service.InboxProjectionService;
import com.xiaoyi.inbox.websocket.InboxMessagesWebSocketEventPublisher;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.isNull;

class InboxConversationServiceTest {
    private ChatMessageRepository chatMessageRepository;
    private ChatParticipantRepository chatParticipantRepository;
    private InboxConversationRepository inboxConversationRepository;
    private InboxConversationStateLogRepository inboxConversationStateLogRepository;
    private TenantContextAccessor tenantContextAccessor;
    private EntityManager entityManager;
    private InboxMessagesWebSocketEventPublisher inboxMessagesWebSocketEventPublisher;
    private InboxProjectionService inboxProjectionService;
    private InboxSidebarRealtimeService inboxSidebarRealtimeService;
    private InboxConversationService service;

    @BeforeEach
    void setUp() {
        chatMessageRepository = Mockito.mock(ChatMessageRepository.class);
        chatParticipantRepository = Mockito.mock(ChatParticipantRepository.class);
        inboxConversationRepository = Mockito.mock(InboxConversationRepository.class);
        inboxConversationStateLogRepository = Mockito.mock(InboxConversationStateLogRepository.class);
        tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        entityManager = Mockito.mock(EntityManager.class);
        inboxMessagesWebSocketEventPublisher = Mockito.mock(InboxMessagesWebSocketEventPublisher.class);
        inboxProjectionService = Mockito.mock(InboxProjectionService.class);
        inboxSidebarRealtimeService = Mockito.mock(InboxSidebarRealtimeService.class);
        Mockito.when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        service = new InboxConversationService(
            chatMessageRepository,
            chatParticipantRepository,
            inboxConversationRepository,
            inboxConversationStateLogRepository,
            tenantContextAccessor,
            new ObjectMapper(),
            entityManager,
            inboxMessagesWebSocketEventPublisher,
            inboxProjectionService,
            () -> inboxSidebarRealtimeService
        );
    }

    @Test
    void takeOverShouldThrowConflictWhenConcurrentWriteChangedState() {
        InboxConversation original = buildConversation(1L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 1);
        InboxConversation latest = buildConversation(2L, InboxServiceMode.AI, InboxQueueType.BLACKLIST, false, 1);
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(latest));
        Mockito.when(inboxConversationRepository.updateStateIfProjectionUpdatedAt(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(InboxServiceMode.MANUAL),
            Mockito.eq(InboxQueueType.MANUAL_QUEUE),
            Mockito.eq(false),
            Mockito.eq("agent-1"),
            Mockito.eq(123L),
            Mockito.eq(1L),
            Mockito.anyLong(),
            Mockito.any()
        )).thenReturn(0L);

        var exception = assertThrows(
            InboxConversationConflictException.class,
            () -> service.takeOver("conversation-1", "agent-1", 123L, "接管")
        );

        assertEquals("会话状态冲突，请刷新后重试", exception.getMessage());
        Mockito.verify(inboxConversationStateLogRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void takeOverShouldThrow503WhenConcurrentWriteEntersRebuild() {
        InboxConversation original = buildConversation(1L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 1);
        InboxConversation latest = buildConversation(-1L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 1);
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(latest));
        Mockito.when(inboxConversationRepository.updateStateIfProjectionUpdatedAt(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(InboxServiceMode.MANUAL),
            Mockito.eq(InboxQueueType.MANUAL_QUEUE),
            Mockito.eq(false),
            Mockito.eq("agent-1"),
            Mockito.eq(123L),
            Mockito.eq(1L),
            Mockito.anyLong(),
            Mockito.any()
        )).thenReturn(0L);

        assertThrows(
            InboxConversationRebuildInProgressException.class,
            () -> service.takeOver("conversation-1", "agent-1", 123L, "接管")
        );
        Mockito.verify(inboxConversationStateLogRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void markAsReadShouldReturnLatestUnreadWhenCompareAndSetLosesRace() {
        InboxConversation original = buildConversation(10L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 1);
        InboxConversation latest = buildConversation(11L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 2);
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(latest));
        Mockito.when(inboxConversationRepository.updateUnreadCountIfUnchanged(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(1),
            Mockito.eq(0),
            Mockito.eq(10L),
            Mockito.any()
        )).thenReturn(0L);

        InboxConversation result = service.markAsRead("conversation-1", "agent-1");

        assertSame(latest, result);
        assertEquals(2, result.getUnreadCount());
    }

    @Test
    void listShouldConvertKeywordToLowercaseLikePattern() {
        Mockito.when(inboxConversationRepository.search(
            Mockito.eq("tenant-1"),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            Mockito.eq("%hello world%"),
            Mockito.any()
        )).thenReturn(io.micronaut.data.model.Page.empty());

        service.list(0, 20, null, null, null, null, "  HeLLo World  ");

        Mockito.verify(inboxConversationRepository).search(
            Mockito.eq("tenant-1"),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            Mockito.eq("%hello world%"),
            Mockito.any()
        );
    }

    @Test
    void markAsReadShouldPublishConversationUpdatedWhenUnreadClears() {
        InboxConversation original = buildConversation(10L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 2);
        InboxConversation updated = buildConversation(11L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 0);
        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(updated));
        Mockito.when(inboxConversationRepository.updateUnreadCountIfUnchanged(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(2),
            Mockito.eq(0),
            Mockito.eq(10L),
            Mockito.any()
        )).thenReturn(1L);

        InboxConversation result = service.markAsRead("conversation-1", "agent-1");

        assertSame(updated, result);
        Mockito.verify(inboxMessagesWebSocketEventPublisher).publishConversationUpdated(updated);
    }

    @Test
    void takeOverShouldNotifySidebarCoordinatorThroughRealtimeLifecycle() {
        InboxConversation original = buildConversation(10L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 0);
        original.setAssignedAgentId(null);
        original.setManualTakeoverUntil(null);
        InboxConversation updated = buildConversation(11L, InboxServiceMode.MANUAL, InboxQueueType.MANUAL_QUEUE, false, 0);
        updated.setAssignedAgentId("agent-1");
        updated.setManualTakeoverUntil(123L);

        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(updated));
        Mockito.when(inboxConversationRepository.updateStateIfProjectionUpdatedAt(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(InboxServiceMode.MANUAL),
            Mockito.eq(InboxQueueType.MANUAL_QUEUE),
            Mockito.eq(false),
            Mockito.eq("agent-1"),
            Mockito.eq(123L),
            Mockito.eq(10L),
            Mockito.anyLong(),
            Mockito.any()
        )).thenReturn(1L);
        Mockito.when(inboxConversationStateLogRepository.save(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));

        InboxConversation result = service.takeOver("conversation-1", "agent-1", 123L, "接管");

        assertSame(updated, result);
        Mockito.verify(inboxSidebarRealtimeService).onConversationStateChanged(Mockito.any(InboxConversation.class), Mockito.eq(updated));
    }

    @Test
    void pinShouldNotNotifySidebarCoordinatorForNonClaimStateChanges() {
        InboxConversation original = buildConversation(10L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 0);
        original.setAssignedAgentId(null);
        original.setManualTakeoverUntil(null);
        InboxConversation updated = buildConversation(11L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, true, 0);
        updated.setAssignedAgentId(null);
        updated.setManualTakeoverUntil(null);

        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(updated));
        Mockito.when(inboxConversationRepository.updateStateIfProjectionUpdatedAt(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(InboxServiceMode.AI),
            Mockito.eq(InboxQueueType.AI_QUEUE),
            Mockito.eq(true),
            Mockito.isNull(),
            Mockito.isNull(),
            Mockito.eq(10L),
            Mockito.anyLong(),
            Mockito.any()
        )).thenReturn(1L);
        Mockito.when(inboxConversationStateLogRepository.save(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.setPinned("conversation-1", true, "agent-1", "置顶");

        Mockito.verifyNoInteractions(inboxSidebarRealtimeService);
    }

    @Test
    void rebuildShouldProjectFromCleanBaselineInsteadOfCorruptedLiveRow() {
        InboxConversation original = buildConversation(10L, InboxServiceMode.MANUAL, InboxQueueType.MANUAL_QUEUE, true, 99);
        original.setTenantId("tenant-1");
        original.setCreatedTime(LocalDateTime.parse("2026-04-18T10:00:00"));
        original.setUpdatedTime(LocalDateTime.parse("2026-04-18T10:05:00"));
        original.setChatId("chat-1");
        original.setBotId("bot-1");
        original.setConversationType(InboxConversationType.PRIVATE);
        original.setLastMessageId("dirty-msg");
        original.setLastMessageAt(999L);
        original.setLastMessagePreview("dirty-preview");
        original.setSubtitle("dirty-subtitle");
        original.setAssignedAgentId("dirty-agent");
        original.setManualTakeoverUntil(123456L);

        ChatMessage message = buildMessage("msg-1", 1000L);
        InboxConversation projected = buildConversation(-1L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 1);

        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(projected));
        Mockito.when(inboxConversationRepository.updateProjectionUpdatedAtIfUnchanged(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(10L),
            Mockito.eq(-1L),
            Mockito.any()
        )).thenReturn(1L);
        Mockito.when(chatMessageRepository.findByConversationKeyAndTenantIdOrderByOccurredAtAsc("conversation-1", "tenant-1"))
            .thenReturn(List.of(message));
        Mockito.when(inboxConversationStateLogRepository.findByConversationKeyAndTenantIdOrderByCreatedTimeAscIdAsc("conversation-1", "tenant-1"))
            .thenReturn(List.of());
        Mockito.when(inboxProjectionService.projectMessageOntoConversationDuringRebuild(
            Mockito.eq(message),
            Mockito.isNull(),
            Mockito.any(InboxConversation.class),
            Mockito.eq("chat-1"),
            Mockito.eq("bot-1"),
            Mockito.eq(false)
        )).thenReturn(projected);

        service.rebuildConversation("conversation-1");

        ArgumentCaptor<InboxConversation> baselineCaptor = ArgumentCaptor.forClass(InboxConversation.class);
        Mockito.verify(inboxProjectionService).projectMessageOntoConversationDuringRebuild(
            Mockito.eq(message),
            Mockito.isNull(),
            baselineCaptor.capture(),
            Mockito.eq("chat-1"),
            Mockito.eq("bot-1"),
            Mockito.eq(false)
        );
        InboxConversation baseline = baselineCaptor.getValue();
        assertEquals(0, baseline.getUnreadCount());
        assertNull(baseline.getLastMessageId());
        assertNull(baseline.getLastMessageAt());
        assertNull(baseline.getLastMessagePreview());
        assertNull(baseline.getSubtitle());
        assertEquals(InboxServiceMode.AI, baseline.getServiceMode());
        assertEquals(InboxQueueType.AI_QUEUE, baseline.getQueueType());
        assertEquals(-1L, baseline.getProjectionUpdatedAt());
    }

    @Test
    void rebuildShouldReplayStateLogsUsingCreatedTimeAndIdAscendingOrder() {
        InboxConversation original = buildConversation(10L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 0);
        original.setTenantId("tenant-1");
        original.setCreatedTime(LocalDateTime.parse("2026-04-18T10:00:00"));
        original.setUpdatedTime(LocalDateTime.parse("2026-04-18T10:05:00"));
        InboxConversation locked = buildConversation(-1L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 0);
        locked.setTenantId("tenant-1");

        InboxConversationStateLog stateLog = new InboxConversationStateLog();
        stateLog.setId("01HXYZ");
        stateLog.setConversationKey("conversation-1");
        stateLog.setAfterStateJson("{\"serviceMode\":\"MANUAL\",\"queueType\":\"MANUAL_QUEUE\",\"pinned\":true,\"assignedAgentId\":\"agent-1\",\"manualTakeoverUntil\":123}");

        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(locked), Optional.of(locked));
        Mockito.when(inboxConversationRepository.updateProjectionUpdatedAtIfUnchanged(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(10L),
            Mockito.eq(-1L),
            Mockito.any()
        )).thenReturn(1L);
        Mockito.when(chatMessageRepository.findByConversationKeyAndTenantIdOrderByOccurredAtAsc("conversation-1", "tenant-1"))
            .thenReturn(List.of());
        Mockito.when(inboxConversationStateLogRepository.findByConversationKeyAndTenantIdOrderByCreatedTimeAscIdAsc("conversation-1", "tenant-1"))
            .thenReturn(List.of(stateLog));

        service.rebuildConversation("conversation-1");

        Mockito.verify(inboxConversationStateLogRepository).findByConversationKeyAndTenantIdOrderByCreatedTimeAscIdAsc("conversation-1", "tenant-1");
        ArgumentCaptor<InboxConversation> updateCaptor = ArgumentCaptor.forClass(InboxConversation.class);
        Mockito.verify(inboxConversationRepository).update(updateCaptor.capture());
        InboxConversation replayed = updateCaptor.getValue();
        assertEquals(InboxServiceMode.MANUAL, replayed.getServiceMode());
        assertEquals(InboxQueueType.MANUAL_QUEUE, replayed.getQueueType());
        assertTrue(replayed.getPinned());
        assertEquals("agent-1", replayed.getAssignedAgentId());
        assertEquals(123L, replayed.getManualTakeoverUntil());
    }

    @Test
    void rebuildShouldRestoreOriginalProjectionVersionWhenReplayFails() {
        InboxConversation original = buildConversation(10L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 1);
        original.setTenantId("tenant-1");
        original.setUpdatedTime(LocalDateTime.parse("2026-04-18T10:05:00"));
        original.setChatId("chat-1");
        original.setBotId("bot-1");
        InboxConversation locked = buildConversation(-1L, InboxServiceMode.AI, InboxQueueType.AI_QUEUE, false, 1);
        locked.setTenantId("tenant-1");
        ChatMessage message = buildMessage("msg-1", 1000L);

        Mockito.when(inboxConversationRepository.findByConversationKeyAndTenantId("conversation-1", "tenant-1"))
            .thenReturn(Optional.of(original), Optional.of(locked));
        Mockito.when(inboxConversationRepository.updateProjectionUpdatedAtIfUnchanged(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(10L),
            Mockito.eq(-1L),
            Mockito.any()
        )).thenReturn(1L);
        Mockito.when(chatMessageRepository.findByConversationKeyAndTenantIdOrderByOccurredAtAsc("conversation-1", "tenant-1"))
            .thenReturn(List.of(message));
        Mockito.when(inboxProjectionService.projectMessageOntoConversationDuringRebuild(
            Mockito.eq(message),
            Mockito.isNull(),
            Mockito.any(InboxConversation.class),
            Mockito.anyString(),
            Mockito.anyString(),
            Mockito.eq(false)
        )).thenThrow(new IllegalStateException("broken replay"));
        Mockito.when(inboxConversationRepository.restoreProjectionUpdatedAtIfLocked(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(-1L),
            Mockito.eq(10L),
            Mockito.eq(LocalDateTime.parse("2026-04-18T10:05:00"))
        )).thenReturn(1L);

        assertThrows(IllegalStateException.class, () -> service.rebuildConversation("conversation-1"));

        Mockito.verify(inboxConversationRepository).restoreProjectionUpdatedAtIfLocked(
            Mockito.eq("id-1"),
            Mockito.eq("tenant-1"),
            Mockito.eq(-1L),
            Mockito.eq(10L),
            Mockito.eq(LocalDateTime.parse("2026-04-18T10:05:00"))
        );
    }

    private ChatMessage buildMessage(String id, long occurredAt) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setConversationKey("conversation-1");
        message.setCustomerKey("customer-1");
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(ChatSenderRole.CUSTOMER);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent("hello");
        message.setOccurredAt(occurredAt);
        message.setRecalled(false);
        return message;
    }

    private InboxConversation buildConversation(long projectionUpdatedAt, InboxServiceMode serviceMode, InboxQueueType queueType, boolean pinned, int unreadCount) {
        InboxConversation conversation = new InboxConversation();
        conversation.setId("id-1");
        conversation.setConversationKey("conversation-1");
        conversation.setProjectionUpdatedAt(projectionUpdatedAt);
        conversation.setServiceMode(serviceMode);
        conversation.setQueueType(queueType);
        conversation.setPinned(pinned);
        conversation.setUnreadCount(unreadCount);
        return conversation;
    }
}
