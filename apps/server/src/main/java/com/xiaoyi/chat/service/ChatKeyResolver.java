package com.xiaoyi.chat.service;

import jakarta.inject.Singleton;

@Singleton
public class ChatKeyResolver {
    public String resolveConversationKey(String chatId, String contactId, String roomId, String roomWecomChatId, boolean groupChat) {
        if (groupChat) {
            return firstNonBlank(chatId, roomId, roomWecomChatId, contactId);
        }
        return firstNonBlank(chatId, contactId);
    }

    public String resolveCustomerKey(String chatExternalUserId, String externalUserId, String contactId, boolean coworker) {
        if (chatExternalUserId != null && !chatExternalUserId.isBlank()) {
            return chatExternalUserId.trim();
        }
        if (coworker) {
            return firstNonBlank(contactId, externalUserId);
        }
        return firstNonBlank(externalUserId, contactId);
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
