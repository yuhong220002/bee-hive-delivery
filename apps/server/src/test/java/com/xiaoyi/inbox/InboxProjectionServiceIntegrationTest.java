package com.xiaoyi.inbox;

import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.chat.service.ChatParticipantService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.repository.InboxConversationRepository;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.service.InboxCustomerProfileService;
import com.xiaoyi.inbox.service.InboxProjectionService;
import com.xiaoyi.juzi.enums.JuziMessageType;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class InboxProjectionServiceIntegrationTest {
    @Inject
    ChatMessageService chatMessageService;

    @Inject
    ChatParticipantService chatParticipantService;

    @Inject
    InboxProjectionService inboxProjectionService;

    @Inject
    InboxCustomerProfileService inboxCustomerProfileService;

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Inject
    InboxConversationRepository inboxConversationRepository;

    @Test
    void shouldProjectInboundMessageIntoConversationAndCustomerProfile() {
        tenantContextAccessor.withTenantId("tenant-inbox-projection", () -> {
            ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
                "customer-1",
                "external-1",
                "chat-external-1",
                "contact-1",
                "投影客户",
                "https://img.example.com/avatar.png",
                "1",
                false,
                1743120000000L
            ));
            var storeResult = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-1",
                "conversation-1",
                "customer-1",
                "投影客户",
                JuziMessageType.TEXT,
                "hello inbox",
                "{\"text\":\"hello inbox\"}",
                null,
                "6",
                1743120000000L,
                "evt-1",
                false,
                null
            ));

            var conversation = inboxProjectionService.projectMessage(storeResult.chatMessage(), participant, "chat-1", "bot-1", false);
            var profile = inboxCustomerProfileService.getByCustomerKey("customer-1");

            assertEquals("投影客户", conversation.getTitle());
            assertEquals("hello inbox", conversation.getLastMessagePreview());
            assertEquals(1, conversation.getUnreadCount());
            assertNotNull(profile);
            assertEquals("投影客户", profile.getDisplayName());
            return null;
        });
    }

    @Test
    void shouldProtectLatestPreviewFromOutOfOrderMessage() {
        tenantContextAccessor.withTenantId("tenant-inbox-order", () -> {
            ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
                "customer-2",
                "external-2",
                "chat-external-2",
                "contact-2",
                "乱序客户",
                null,
                "1",
                false,
                1743121000000L
            ));
            var latest = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-latest",
                "conversation-2",
                "customer-2",
                "乱序客户",
                JuziMessageType.TEXT,
                "newest message",
                null,
                null,
                "6",
                1743121005000L,
                "evt-latest",
                false,
                null
            ));
            inboxProjectionService.projectMessage(latest.chatMessage(), participant, "chat-2", "bot-2", false);

            var older = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-older",
                "conversation-2",
                "customer-2",
                "乱序客户",
                JuziMessageType.TEXT,
                "older message",
                null,
                null,
                "6",
                1743121000000L,
                "evt-older",
                false,
                null
            ));
            var conversation = inboxProjectionService.projectMessage(older.chatMessage(), participant, "chat-2", "bot-2", false);

            assertEquals("newest message", conversation.getLastMessagePreview());
            assertEquals(2, conversation.getUnreadCount());
            return null;
        });
    }

    @Test
    void shouldTreatManualModeWithFutureDeadlineAsActiveTakeover() {
        tenantContextAccessor.withTenantId("tenant-inbox-manual-active", () -> {
            ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
                "customer-3",
                "external-3",
                "chat-external-3",
                "contact-3",
                "接管客户",
                null,
                "1",
                false,
                1743122000000L
            ));
            var storeResult = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-manual-active",
                "conversation-3",
                "customer-3",
                "接管客户",
                JuziMessageType.TEXT,
                "manual active",
                null,
                null,
                "6",
                1743122000000L,
                "evt-manual-active",
                false,
                null
            ));

            var conversation = inboxProjectionService.projectMessage(storeResult.chatMessage(), participant, "chat-3", "bot-3", false);
            conversation.setServiceMode(InboxServiceMode.MANUAL);
            conversation.setManualTakeoverUntil(System.currentTimeMillis() + 60_000);
            inboxConversationRepository.update(conversation);

            assertTrue(inboxProjectionService.isManualTakeoverActive("conversation-3", System.currentTimeMillis()));
            return null;
        });
    }

    @Test
    void shouldTreatExpiredManualModeAsInactiveTakeover() {
        tenantContextAccessor.withTenantId("tenant-inbox-manual-expired", () -> {
            ChatParticipant participant = chatParticipantService.upsertParticipant(new ChatParticipantService.UpsertChatParticipantCommand(
                "customer-4",
                "external-4",
                "chat-external-4",
                "contact-4",
                "过期接管客户",
                null,
                "1",
                false,
                1743123000000L
            ));
            var storeResult = chatMessageService.storeInboundJuziMessage(new ChatMessageService.StoreInboundJuziMessageCommand(
                "msg-manual-expired",
                "conversation-4",
                "customer-4",
                "过期接管客户",
                JuziMessageType.TEXT,
                "manual expired",
                null,
                null,
                "6",
                1743123000000L,
                "evt-manual-expired",
                false,
                null
            ));

            var conversation = inboxProjectionService.projectMessage(storeResult.chatMessage(), participant, "chat-4", "bot-4", false);
            conversation.setServiceMode(InboxServiceMode.MANUAL);
            conversation.setManualTakeoverUntil(System.currentTimeMillis() - 60_000);
            inboxConversationRepository.update(conversation);

            assertFalse(inboxProjectionService.isManualTakeoverActive("conversation-4", System.currentTimeMillis()));
            return null;
        });
    }
}
