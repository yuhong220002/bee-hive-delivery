package com.xiaoyi.chat;

import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.enums.JuziMessageType;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MicronautTest(transactional = false)
class ChatMessageServiceIntegrationTest {
    @Inject
    ChatMessageService chatMessageService;

    @Inject
    ChatMessageRepository chatMessageRepository;

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Test
    void shouldStoreInboundMessageAndIgnoreDuplicate() {
        ChatMessageService.StoreResult first = tenantContextAccessor.withTenantId("tenant-chat-message", () ->
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-1",
                "chat-1",
                "customer-1",
                "张三",
                JuziMessageType.TEXT,
                "hello",
                "{\"text\":\"hello\"}",
                null,
                "6",
                1743120000000L,
                "evt-1",
                false,
                null
            ))
        );

        ChatMessageService.StoreResult duplicate = tenantContextAccessor.withTenantId("tenant-chat-message", () ->
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-1",
                "chat-1",
                "customer-1",
                "张三",
                JuziMessageType.TEXT,
                "hello",
                "{\"text\":\"hello\"}",
                null,
                "6",
                1743120000000L,
                "evt-1",
                false,
                null
            ))
        );

        assertEquals(ChatMessageService.PersistStatus.NEW, first.status());
        assertEquals(ChatMessageService.PersistStatus.DUPLICATE, duplicate.status());
        long count = tenantContextAccessor.withTenantId("tenant-chat-message", () ->
            chatMessageRepository.countByConversationKeyAndTenantId("chat-1", "tenant-chat-message")
        );
        assertEquals(1, count);
    }

    @Test
    void shouldStoreOutboundAiMessage() {
        tenantContextAccessor.withTenantId("tenant-chat-outbound", () -> {
            chatMessageService.storeOutboundAiMessage(new ChatMessageService.StoreOutboundAiMessageCommand(
                null,
                "chat-2",
                "customer-2",
                "AI客服",
                "assistant reply",
                1743121000000L,
                null
            ));
            return null;
        });

        ChatMessageType messageType = tenantContextAccessor.withTenantId("tenant-chat-outbound", () ->
            chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc("chat-2", "tenant-chat-outbound")
                .getFirst()
                .getMessageType()
        );
        assertEquals(ChatMessageType.TEXT, messageType);
    }

    @Test
    void shouldBuildPromptHistoryFromCustomerAndAiMessagesOnly() {
        tenantContextAccessor.withTenantId("tenant-chat-history", () -> {
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-1",
                "chat-history-1",
                "customer-history-1",
                "张三",
                JuziMessageType.TEXT,
                "第一句",
                "{\"text\":\"第一句\"}",
                null,
                "6",
                1743126000000L,
                "evt-1",
                false,
                null
            ));
            chatMessageService.storeOutboundAiMessage(new ChatMessageService.StoreOutboundAiMessageCommand(
                null,
                "chat-history-1",
                "customer-history-1",
                "AI客服",
                "第二句",
                1743126001000L,
                null
            ));
            chatMessageService.storeOutboundAgentMessage(new ChatMessageService.StoreOutboundAgentMessageCommand(
                null,
                "chat-history-1",
                "customer-history-1",
                "人工客服",
                "这句不该进 prompt",
                1743126002000L
            ));
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-2",
                "chat-history-1",
                "customer-history-1",
                "系统",
                JuziMessageType.RECALL,
                "[用户撤回了一条消息]",
                "{\"content\":\"msg-1\"}",
                null,
                "11",
                1743126003000L,
                "evt-2",
                false,
                "msg-1"
            ));
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-history", () -> {
            var history = chatMessageService.getRecentPromptHistory("chat-history-1", 10, null);
            assertEquals(1, history.size());
            assertEquals("assistant", history.getFirst().get("role"));
            assertEquals("第二句", history.getFirst().get("content"));
            return null;
        });
    }

    @Test
    void shouldExcludeUnsupportedCustomerMessagesBeforeApplyingHistoryLimit() {
        tenantContextAccessor.withTenantId("tenant-chat-history-filter", () -> {
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-video",
                "chat-history-filter-1",
                "customer-history-filter-1",
                "张三",
                JuziMessageType.VIDEO,
                "[用户发送了一段视频]",
                "{\"videoUrl\":\"https://video.example.com/1.mp4\"}",
                null,
                "6",
                1743126500000L,
                "evt-video",
                false,
                null
            ));
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-text-1",
                "chat-history-filter-1",
                "customer-history-filter-1",
                "张三",
                JuziMessageType.TEXT,
                "第一句有效消息",
                "{\"text\":\"第一句有效消息\"}",
                null,
                "6",
                1743126501000L,
                "evt-text-1",
                false,
                null
            ));
            chatMessageService.storeOutboundAiMessage(new ChatMessageService.StoreOutboundAiMessageCommand(
                null,
                "chat-history-filter-1",
                "customer-history-filter-1",
                "AI客服",
                "第二句有效消息",
                1743126502000L,
                null
            ));
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-history-filter", () -> {
            var history = chatMessageService.getRecentPromptHistory("chat-history-filter-1", 2, null);
            assertEquals(2, history.size());
            assertEquals("第一句有效消息", history.get(0).get("content"));
            assertEquals("user", history.get(0).get("role"));
            assertEquals("第二句有效消息", history.get(1).get("content"));
            assertEquals("assistant", history.get(1).get("role"));
            return null;
        });
    }

    @Test
    void shouldOnlyUseMostRecent100EligibleMessagesForPromptHistory() {
        tenantContextAccessor.withTenantId("tenant-chat-history-window", () -> {
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-000",
                "chat-history-window-1",
                "customer-history-window-1",
                "张三",
                JuziMessageType.TEXT,
                "older-than-window",
                "{\"text\":\"older-than-window\"}",
                null,
                "6",
                1743126600000L,
                "evt-000",
                false,
                null
            ));

            for (int index = 1; index <= 100; index++) {
                String suffix = String.format("%03d", index);
                chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                    "msg-" + suffix,
                    "chat-history-window-1",
                    "customer-history-window-1",
                    "张三",
                    JuziMessageType.TEXT,
                    "recent-" + suffix,
                    "{\"text\":\"recent-" + suffix + "\"}",
                    null,
                    "6",
                    1743126600000L + index * 1000L,
                    "evt-" + suffix,
                    false,
                    null
                ));
            }
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-history-window", () -> {
            var history = chatMessageService.getRecentPromptHistory("chat-history-window-1", 200, null);
            assertEquals(100, history.size());
            assertEquals("user", history.getFirst().get("role"));
            assertEquals("recent-001", history.getFirst().get("content"));
            assertEquals("user", history.getLast().get("role"));
            assertEquals("recent-100", history.getLast().get("content"));
            return null;
        });
    }

    @Test
    void shouldReturnEmptyPromptHistoryWhenMaxMessagesIsZero() {
        tenantContextAccessor.withTenantId("tenant-chat-history-zero", () -> {
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-zero-1",
                "chat-history-zero-1",
                "customer-history-zero-1",
                "张三",
                JuziMessageType.TEXT,
                "still-not-used",
                "{\"text\":\"still-not-used\"}",
                null,
                "6",
                1743126700000L,
                "evt-zero-1",
                false,
                null
            ));
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-history-zero", () -> {
            var history = chatMessageService.getRecentPromptHistory("chat-history-zero-1", 0, null);
            assertEquals(0, history.size());
            return null;
        });
    }

    @Test
    void shouldExcludeCurrentInboundMessageFromPromptHistory() {
        tenantContextAccessor.withTenantId("tenant-chat-history-exclude", () -> {
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-old",
                "chat-history-2",
                "customer-history-2",
                "张三",
                JuziMessageType.TEXT,
                "旧消息",
                "{\"text\":\"旧消息\"}",
                null,
                "6",
                1743127000000L,
                "evt-old",
                false,
                null
            ));
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-current",
                "chat-history-2",
                "customer-history-2",
                "张三",
                JuziMessageType.TEXT,
                "当前消息",
                "{\"text\":\"当前消息\"}",
                null,
                "6",
                1743127001000L,
                "evt-current",
                false,
                null
            ));
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-history-exclude", () -> {
            var history = chatMessageService.getRecentPromptHistory("chat-history-2", 10, "msg-current");
            assertEquals(1, history.size());
            assertEquals("旧消息", history.getFirst().get("content"));
            assertEquals("user", history.getFirst().get("role"));
            return null;
        });
    }

    @Test
    void shouldStoreRecallMessageAndBackfillTargetMessage() {
        tenantContextAccessor.withTenantId("tenant-chat-recall", () -> {
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-origin",
                "chat-3",
                "customer-3",
                "张三",
                JuziMessageType.TEXT,
                "hello",
                "{\"text\":\"hello\"}",
                null,
                "6",
                1743122000000L,
                "evt-origin",
                false,
                null
            ));

            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-recall",
                "chat-3",
                "customer-3",
                "张三",
                JuziMessageType.RECALL,
                "[用户撤回了一条消息]",
                "{\"content\":\"msg-origin\"}",
                null,
                "11",
                1743122001000L,
                "evt-recall",
                false,
                "msg-origin"
            ));
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-recall", () -> {
            var target = chatMessageRepository.findByProviderAndProviderMessageIdAndTenantId("JUZI", "msg-origin", "tenant-chat-recall")
                .orElseThrow();
            var recall = chatMessageRepository.findByProviderAndProviderMessageIdAndTenantId("JUZI", "msg-recall", "tenant-chat-recall")
                .orElseThrow();

            assertEquals(true, target.getRecalled());
            assertEquals(ChatMessageType.RECALL, recall.getMessageType());
            assertEquals("msg-origin", recall.getRecalledTargetProviderMessageId());
            return null;
        });
    }

    @Test
    void shouldClassifyCoworkerInboundMessageAsAgent() {
        tenantContextAccessor.withTenantId("tenant-chat-agent", () -> {
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-agent-1",
                "chat-agent-1",
                "customer-agent-1",
                "坐席A",
                JuziMessageType.TEXT,
                "agent hello",
                "{\"text\":\"agent hello\"}",
                null,
                "7",
                1743123000000L,
                "evt-agent-1",
                true,
                null
            ));
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-agent", () -> {
            var message = chatMessageRepository.findByProviderAndProviderMessageIdAndTenantId("JUZI", "msg-agent-1", "tenant-chat-agent")
                .orElseThrow();
            assertEquals(ChatSenderRole.AGENT, message.getSenderRole());
            assertEquals(ChatMessageDirection.INBOUND, message.getDirection());
            return null;
        });
    }

    @Test
    void shouldClassifySystemInboundMessageAsSystem() {
        tenantContextAccessor.withTenantId("tenant-chat-system", () -> {
            chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-system-1",
                "chat-system-1",
                "customer-system-1",
                "系统",
                JuziMessageType.SYSTEM,
                "[系统消息]",
                "{\"text\":\"system\"}",
                null,
                "10000",
                1743124000000L,
                "evt-system-1",
                false,
                null
            ));
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-system", () -> {
            var message = chatMessageRepository.findByProviderAndProviderMessageIdAndTenantId("JUZI", "msg-system-1", "tenant-chat-system")
                .orElseThrow();
            assertEquals(ChatSenderRole.SYSTEM, message.getSenderRole());
            assertEquals(ChatMessageType.SYSTEM, message.getMessageType());
            return null;
        });
    }

    @Test
    void shouldStoreOutboundAgentMessage() {
        tenantContextAccessor.withTenantId("tenant-chat-agent-out", () -> {
            chatMessageService.storeOutboundAgentMessage(new ChatMessageService.StoreOutboundAgentMessageCommand(
                null,
                "chat-agent-out-1",
                "customer-agent-out-1",
                "坐席B",
                "人工回复内容",
                1743125000000L
            ));
            return null;
        });

        tenantContextAccessor.withTenantId("tenant-chat-agent-out", () -> {
            var messages = chatMessageRepository.findByConversationKeyAndTenantIdOrderByOccurredAtAsc(
                "chat-agent-out-1", "tenant-chat-agent-out"
            );
            assertEquals(1, messages.size());
            var message = messages.getFirst();
            assertEquals(ChatSenderRole.AGENT, message.getSenderRole());
            assertEquals(ChatMessageDirection.OUTBOUND, message.getDirection());
            assertEquals(ChatMessageType.TEXT, message.getMessageType());
            assertEquals("人工回复内容", message.getTextContent());
            assertEquals("坐席B", message.getSenderName());
            return null;
        });
    }
}
