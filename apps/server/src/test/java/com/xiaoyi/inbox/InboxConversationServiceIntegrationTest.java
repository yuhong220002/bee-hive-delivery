package com.xiaoyi.inbox;

import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.chat.service.ChatParticipantService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.dto.ChatMessageListResponse;
import com.xiaoyi.inbox.dto.InboxConversationResponse;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.exception.InboxConversationRebuildInProgressException;
import com.xiaoyi.inbox.repository.InboxConversationRepository;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxProjectionService;
import com.xiaoyi.juzi.enums.JuziMessageType;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class InboxConversationServiceIntegrationTest {
    @Inject
    ChatMessageService chatMessageService;

    @Inject
    ChatParticipantService chatParticipantService;

    @Inject
    InboxProjectionService inboxProjectionService;

    @Inject
    InboxConversationService inboxConversationService;

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Inject
    ChatMessageRepository chatMessageRepository;

    @Inject
    InboxConversationRepository inboxConversationRepository;

    @Test
    void shouldPersistStateOperationsAndLogs() {
        tenantContextAccessor.withTenantId("tenant-inbox-state", () -> {
            ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
                "customer-state-1",
                "external-state-1",
                "chat-external-state-1",
                "contact-state-1",
                "状态客户",
                null,
                "1",
                false,
                1743122000000L
            ));
            var message = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-state-1",
                "conversation-state-1",
                "customer-state-1",
                "状态客户",
                JuziMessageType.TEXT,
                "state hello",
                null,
                null,
                "6",
                1743122000000L,
                "evt-state-1",
                false,
                null
            ));
            inboxProjectionService.projectMessage(message.chatMessage(), participant, "chat-state-1", "bot-state-1", false);

            inboxConversationService.takeOver("conversation-state-1", "agent-1", 1743130000000L, "人工接管");
            inboxConversationService.setPinned("conversation-state-1", true, "agent-1", "置顶");
            inboxConversationService.setBlacklisted("conversation-state-1", true, "agent-1", "拉黑");
            var released = inboxConversationService.release("conversation-state-1", "agent-1", "恢复AI");

            assertEquals(InboxServiceMode.AI, released.getServiceMode());
            assertEquals(InboxQueueType.AI_QUEUE, released.getQueueType());
            assertEquals(true, released.getPinned());
            assertEquals(4, inboxConversationService.listStateLogs("conversation-state-1").size());
            return null;
        });
    }

    @Test
    void shouldReturnLatest200VisibleMessagesInAscendingOrder() {
        ChatMessageListResponse response = tenantContextAccessor.withTenantId("tenant-inbox-timeline", () -> {
            ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
                "customer-timeline-1",
                "external-timeline-1",
                "chat-external-timeline-1",
                "contact-timeline-1",
                "时间线客户",
                null,
                "1",
                false,
                1743122000000L
            ));

            var firstResult = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-timeline-001",
                "conversation-timeline-1",
                "customer-timeline-1",
                "时间线客户",
                JuziMessageType.TEXT,
                "message-001",
                null,
                null,
                "6",
                1743122000001L,
                "evt-timeline-001",
                false,
                null
            ));
            inboxProjectionService.projectMessage(firstResult.chatMessage(), participant, "chat-timeline-1", "bot-timeline-1", false);

            for (int i = 2; i <= 205; i++) {
                String suffix = "%03d".formatted(i);
                chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                    "msg-timeline-" + suffix,
                    "conversation-timeline-1",
                    "customer-timeline-1",
                    "时间线客户",
                    JuziMessageType.TEXT,
                    "message-" + suffix,
                    null,
                    null,
                    "6",
                    1743122000000L + i,
                    "evt-timeline-" + suffix,
                    false,
                    null
                ));
            }

            markRecalled("msg-timeline-010");
            markRecalled("msg-timeline-050");
            markRecalled("msg-timeline-150");

            return inboxConversationService.listMessages("conversation-timeline-1");
        });

        assertEquals(200, response.items().size());
        assertTrue(response.hasMore());
        assertEquals("conversation-timeline-1", response.items().getFirst().conversationKey());
        assertEquals("conversation-timeline-1", response.items().getLast().conversationKey());
        assertEquals("message-003", response.items().getFirst().textContent());
        assertEquals("message-205", response.items().getLast().textContent());
        assertEquals(1743122000003L, response.items().getFirst().occurredAt());
        assertEquals(1743122000205L, response.items().getLast().occurredAt());
        assertTrue(response.items().stream().noneMatch(item -> item.recalled()));
        assertTrue(response.items().stream().noneMatch(item -> "message-010".equals(item.textContent())));
        assertTrue(response.items().stream().noneMatch(item -> "message-050".equals(item.textContent())));
        assertTrue(response.items().stream().noneMatch(item -> "message-150".equals(item.textContent())));
        for (int i = 1; i < response.items().size(); i++) {
            assertTrue(response.items().get(i - 1).occurredAt() <= response.items().get(i).occurredAt());
        }
    }

    @Test
    void shouldFilterConversationsByIntentAndRiskFlags() {
        tenantContextAccessor.withTenantId("tenant-inbox-filters", () -> {
            createConversationWithFlags("conversation-filter-intent", "customer-filter-intent", "高意向客户", "[\"intent\"]", null, 1743126000000L);
            createConversationWithFlags("conversation-filter-risk", "customer-filter-risk", "高风险客户", null, "[\"risk\"]", 1743126001000L);
            createConversationWithFlags("conversation-filter-both", "customer-filter-both", "双标签客户", "[\"intent\"]", "[\"risk\"]", 1743126002000L);
            createConversationWithFlags("conversation-filter-none", "customer-filter-none", "普通客户", null, null, 1743126003000L);
            return null;
        });

        var intentOnly = tenantContextAccessor.withTenantId(
            "tenant-inbox-filters",
            () -> inboxConversationService.list(0, 20, null, null, true, null, null)
        );
        var riskOnly = tenantContextAccessor.withTenantId(
            "tenant-inbox-filters",
            () -> inboxConversationService.list(0, 20, null, null, null, true, null)
        );
        var both = tenantContextAccessor.withTenantId(
            "tenant-inbox-filters",
            () -> inboxConversationService.list(0, 20, null, null, true, true, null)
        );

        assertEquals(List.of("conversation-filter-both", "conversation-filter-intent"), intentOnly.getContent().stream().map(c -> c.getConversationKey()).toList());
        assertEquals(List.of("conversation-filter-both", "conversation-filter-risk"), riskOnly.getContent().stream().map(c -> c.getConversationKey()).toList());
        assertEquals(List.of("conversation-filter-both"), both.getContent().stream().map(c -> c.getConversationKey()).toList());
    }

    @Test
    void shouldFilterConversationsByKeywordIgnoringCase() {
        tenantContextAccessor.withTenantId("tenant-inbox-keyword", () -> {
            createConversationWithFlags("conversation-keyword-alpha", "customer-keyword-alpha", "Alpha Customer", null, null, 1743127000000L);
            createConversationWithFlags("conversation-keyword-beta", "customer-keyword-beta", "Beta Prospect", null, null, 1743127001000L);
            return null;
        });

        var result = tenantContextAccessor.withTenantId(
            "tenant-inbox-keyword",
            () -> inboxConversationService.list(0, 20, null, null, null, null, "  alpha  ")
        );

        assertEquals(List.of("conversation-keyword-alpha"), result.getContent().stream().map(c -> c.getConversationKey()).toList());
    }

    @Test
    void shouldThrowWhenConversationMissingForTimeline() {
        assertThrows(IllegalArgumentException.class, () -> tenantContextAccessor.withTenantId(
            "tenant-inbox-timeline-missing",
            () -> inboxConversationService.listMessages("missing-conversation")
        ));
    }

    @Test
    void shouldResetUnreadCountIdempotentlyLogAndSkipStateLogWrite() {
        org.slf4j.Logger logger = LoggerFactory.getLogger(InboxConversationService.class);
        Object appender = createListAppender();
        invoke(appender, "start");
        invoke(logger, "addAppender", appenderClass("ch.qos.logback.core.Appender"), appender);
        try {
            tenantContextAccessor.withTenantId("tenant-inbox-read", () -> {
                ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
                    "customer-read-1",
                    "external-read-1",
                    "chat-external-read-1",
                    "contact-read-1",
                    "已读客户",
                    null,
                    "1",
                    false,
                    1743124000000L
                ));
                var message = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                    "msg-read-1",
                    "conversation-read-1",
                    "customer-read-1",
                    "已读客户",
                    JuziMessageType.TEXT,
                    "need read",
                    null,
                    null,
                    "6",
                    1743124000000L,
                    "evt-read-1",
                    false,
                    null
                ));
                var projected = inboxProjectionService.projectMessage(message.chatMessage(), participant, "chat-read-1", "bot-read-1", false);

                projected.setRiskFlagsJson("[\"risk\"]");
                projected.setIntentFlagsJson("[\"intent\"]");
                inboxConversationRepository.update(projected);

                assertEquals(1, projected.getUnreadCount());
                assertEquals(0, inboxConversationService.listStateLogs("conversation-read-1").size());

                var firstRead = inboxConversationService.markAsRead("conversation-read-1", "agent-read-1");
                var secondRead = inboxConversationService.markAsRead("conversation-read-1", "agent-read-1");
                var latest = inboxConversationService.getByConversationKey("conversation-read-1");

                assertEquals(0, firstRead.getUnreadCount());
                assertEquals(0, secondRead.getUnreadCount());
                assertEquals(0, latest.getUnreadCount());
                assertEquals(0, inboxConversationService.listStateLogs("conversation-read-1").size());
                InboxConversationResponse response = InboxConversationResponse.from(latest);
                assertEquals("[\"risk\"]", response.riskFlagsJson());
                assertEquals("[\"intent\"]", response.intentFlagsJson());
                return null;
            });

            List<?> logEvents = readAppenderEvents(appender);
            assertEquals(2, logEvents.size());
            String firstLog = formattedMessage(logEvents.get(0));
            String secondLog = formattedMessage(logEvents.get(1));
            assertTrue(firstLog.contains("conversationKey=conversation-read-1"));
            assertTrue(firstLog.contains("operatorId=agent-read-1"));
            assertTrue(firstLog.contains("oldUnreadCount=1"));
            assertTrue(firstLog.contains("newUnreadCount=0"));
            assertTrue(firstLog.contains("timestamp="));
            assertTrue(secondLog.contains("oldUnreadCount=0"));
            assertTrue(secondLog.contains("newUnreadCount=0"));
        } finally {
            invoke(logger, "detachAppender", appenderClass("ch.qos.logback.core.Appender"), appender);
            invoke(appender, "stop");
        }
    }

    @Test
    void shouldRejectMarkAsReadDuringRebuild() {
        tenantContextAccessor.withTenantId("tenant-inbox-read-rebuild", () -> {
            ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
                "customer-read-rebuild-1",
                "external-read-rebuild-1",
                "chat-external-read-rebuild-1",
                "contact-read-rebuild-1",
                "重建客户",
                null,
                "1",
                false,
                1743125000000L
            ));
            var message = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-read-rebuild-1",
                "conversation-read-rebuild-1",
                "customer-read-rebuild-1",
                "重建客户",
                JuziMessageType.TEXT,
                "rebuild lock",
                null,
                null,
                "6",
                1743125000000L,
                "evt-read-rebuild-1",
                false,
                null
            ));
            var conversation = inboxProjectionService.projectMessage(message.chatMessage(), participant, "chat-read-rebuild-1", "bot-read-rebuild-1", false);
            conversation.setProjectionUpdatedAt(-1L);
            inboxConversationRepository.update(conversation);

            var exception = assertThrows(
                InboxConversationRebuildInProgressException.class,
                () -> inboxConversationService.markAsRead("conversation-read-rebuild-1", "agent-read-1")
            );

            assertEquals("会话状态恢复中，请稍后重试", exception.getMessage());
            assertEquals(1, inboxConversationService.getByConversationKey("conversation-read-rebuild-1").getUnreadCount());
            return null;
        });
    }

    private void markRecalled(String providerMessageId) {
        chatMessageRepository.findByProviderAndProviderMessageIdAndTenantId("JUZI", providerMessageId, "tenant-inbox-timeline")
            .ifPresent(message -> {
                message.setRecalled(true);
                chatMessageRepository.update(message);
            });
    }

    private void createConversationWithFlags(
        String conversationKey,
        String customerKey,
        String customerName,
        String intentFlagsJson,
        String riskFlagsJson,
        long occurredAt
    ) {
        ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
            customerKey,
            "external-" + conversationKey,
            "chat-external-" + conversationKey,
            "contact-" + conversationKey,
            customerName,
            null,
            "1",
            false,
            occurredAt
        ));
        var message = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
            "msg-" + conversationKey,
            conversationKey,
            customerKey,
            customerName,
            JuziMessageType.TEXT,
            "hello-" + conversationKey,
            null,
            null,
            "6",
            occurredAt,
            ("evt-" + conversationKey).substring(0, Math.min(("evt-" + conversationKey).length(), 26)),
            false,
            null
        ));
        var conversation = inboxProjectionService.projectMessage(message.chatMessage(), participant, "chat-" + conversationKey, "bot-" + conversationKey, false);
        conversation.setIntentFlagsJson(intentFlagsJson);
        conversation.setRiskFlagsJson(riskFlagsJson);
        inboxConversationRepository.update(conversation);
    }

    private Object createListAppender() {
        try {
            return appenderClass("ch.qos.logback.core.read.ListAppender").getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法创建日志捕获器", e);
        }
    }

    private List<?> readAppenderEvents(Object appender) {
        try {
            Field listField = appender.getClass().getField("list");
            return (List<?>) listField.get(appender);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法读取日志事件", e);
        }
    }

    private String formattedMessage(Object event) {
        try {
            return (String) event.getClass().getMethod("getFormattedMessage").invoke(event);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法读取日志消息", e);
        }
    }

    private Class<?> appenderClass(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("日志实现不可用: " + className, e);
        }
    }

    private Object invoke(Object target, String methodName, Class<?> parameterType, Object argument) {
        try {
            Method method = target.getClass().getMethod(methodName, parameterType);
            return method.invoke(target, argument);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("调用日志方法失败: " + methodName, e);
        }
    }

    private Object invoke(Object target, String methodName) {
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("调用日志方法失败: " + methodName, e);
        }
    }
}
