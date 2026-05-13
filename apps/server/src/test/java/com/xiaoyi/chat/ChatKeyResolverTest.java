package com.xiaoyi.chat;

import com.xiaoyi.chat.service.ChatKeyResolver;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChatKeyResolverTest {
    private final ChatKeyResolver chatKeyResolver = new ChatKeyResolver();

    @Test
    void shouldResolvePrivateConversationKeyFromChatIdFirst() {
        assertEquals("chat-1", chatKeyResolver.resolveConversationKey("chat-1", "contact-1", null, null, false));
    }

    @Test
    void shouldResolveGroupConversationKeyFromRoomWhenChatIdMissing() {
        assertEquals("room-1", chatKeyResolver.resolveConversationKey(null, "contact-1", "room-1", null, true));
    }

    @Test
    void shouldPreferChatExternalUserIdForCustomerKey() {
        assertEquals("customer-1", chatKeyResolver.resolveCustomerKey("customer-1", "external-1", "contact-1", false));
    }

    @Test
    void shouldUseContactIdForCoworkerWhenChatExternalUserIdMissing() {
        assertEquals("contact-1", chatKeyResolver.resolveCustomerKey(null, "external-1", "contact-1", true));
    }
}
