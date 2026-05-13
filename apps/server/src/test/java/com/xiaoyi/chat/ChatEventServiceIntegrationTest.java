package com.xiaoyi.chat;

import com.xiaoyi.chat.entity.ChatEventCategory;
import com.xiaoyi.chat.entity.ChatEventProcessingStatus;
import com.xiaoyi.chat.repository.ChatEventRepository;
import com.xiaoyi.chat.service.ChatEventService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MicronautTest(transactional = false)
class ChatEventServiceIntegrationTest {
    @Inject
    ChatEventService chatEventService;

    @Inject
    ChatEventRepository chatEventRepository;

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Test
    void shouldStoreRawEventAndIgnoreDuplicate() {
        ChatEventService.StoreResult first = tenantContextAccessor.withTenantId("tenant-chat-event", () ->
            chatEventService.storeRawJuziMessageEvent(new ChatEventService.StoreRawJuziEventCommand(
                "evt-1",
                ChatEventCategory.MESSAGE,
                "7",
                "chat-1",
                "bot-1",
                "contact-1",
                "external-1",
                "customer-1",
                null,
                null,
                1743120000000L,
                1743120001000L,
                "{\"data\":{}}",
                "evt-1"
            ))
        );

        ChatEventService.StoreResult duplicate = tenantContextAccessor.withTenantId("tenant-chat-event", () ->
            chatEventService.storeRawJuziMessageEvent(new ChatEventService.StoreRawJuziEventCommand(
                "evt-1",
                ChatEventCategory.MESSAGE,
                "7",
                "chat-1",
                "bot-1",
                "contact-1",
                "external-1",
                "customer-1",
                null,
                null,
                1743120000000L,
                1743120001000L,
                "{\"data\":{}}",
                "evt-1"
            ))
        );

        assertEquals(ChatEventService.PersistStatus.NEW, first.status());
        assertEquals(ChatEventService.PersistStatus.DUPLICATE, duplicate.status());
        long count = tenantContextAccessor.withTenantId("tenant-chat-event", () ->
            chatEventRepository.countByProviderAndProviderEventIdAndTenantId("JUZI", "evt-1", "tenant-chat-event")
        );
        assertEquals(1, count);
    }

    @Test
    void shouldMarkNormalizedStatus() {
        ChatEventService.StoreResult result = tenantContextAccessor.withTenantId("tenant-chat-event-status", () ->
            chatEventService.storeRawJuziMessageEvent(new ChatEventService.StoreRawJuziEventCommand(
                "evt-2",
                ChatEventCategory.MESSAGE,
                "7",
                "chat-2",
                "bot-2",
                "contact-2",
                "external-2",
                "customer-2",
                null,
                null,
                1743120002000L,
                1743120003000L,
                "{\"data\":{}}",
                "evt-2"
            ))
        );

        tenantContextAccessor.withTenantId("tenant-chat-event-status", () -> {
            chatEventService.markNormalized(result.chatEvent().getId());
            return null;
        });

        ChatEventProcessingStatus status = tenantContextAccessor.withTenantId("tenant-chat-event-status", () ->
            chatEventRepository.findById(result.chatEvent().getId()).orElseThrow().getProcessingStatus()
        );
        assertEquals(ChatEventProcessingStatus.NORMALIZED, status);
    }
}
