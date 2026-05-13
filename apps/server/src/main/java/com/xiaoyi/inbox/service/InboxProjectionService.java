package com.xiaoyi.inbox.service;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.config.InboxAccessGuard;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.sidebar.InboxSidebarRealtimeService;
import com.xiaoyi.inbox.repository.InboxConversationRepository;
import com.xiaoyi.inbox.websocket.InboxMessagesWebSocketEventPublisher;
import jakarta.inject.Provider;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class InboxProjectionService {
    private final InboxConversationRepository inboxConversationRepository;
    private final InboxCustomerProfileService inboxCustomerProfileService;
    private final TenantContextAccessor tenantContextAccessor;
    private final InboxAccessGuard inboxAccessGuard;
    private final InboxMessagesWebSocketEventPublisher inboxMessagesWebSocketEventPublisher;
    private final Provider<InboxSidebarRealtimeService> inboxSidebarRealtimeServiceProvider;

    public InboxConversation projectMessage(ChatMessage chatMessage, ChatParticipant participant, String chatId, String botId, boolean groupChat) {
        InboxConversation saved = projectMessageWithoutPublish(chatMessage, participant, chatId, botId, groupChat);
        inboxMessagesWebSocketEventPublisher.publishMessageCreated(chatMessage);
        inboxMessagesWebSocketEventPublisher.publishConversationUpdated(saved);
        return saved;
    }

    public InboxConversation projectMessageWithoutPublish(ChatMessage chatMessage, ChatParticipant participant, String chatId, String botId, boolean groupChat) {
        return projectMessageWithoutPublish(chatMessage, participant, chatId, botId, groupChat, false);
    }

    public InboxConversation projectMessageWithoutPublishDuringRebuild(ChatMessage chatMessage, ChatParticipant participant, String chatId, String botId, boolean groupChat) {
        return projectMessageWithoutPublish(chatMessage, participant, chatId, botId, groupChat, true);
    }

    public InboxConversation projectMessageWithoutPublishDuringRebuild(
        ChatMessage chatMessage,
        ChatParticipant participant,
        InboxConversation conversation,
        String chatId,
        String botId,
        boolean groupChat
    ) {
        return projectMessage(chatMessage, participant, conversation, chatId, botId, groupChat, true, true);
    }

    public InboxConversation projectMessageOntoConversationDuringRebuild(
        ChatMessage chatMessage,
        ChatParticipant participant,
        InboxConversation conversation,
        String chatId,
        String botId,
        boolean groupChat
    ) {
        return projectMessage(chatMessage, participant, conversation, chatId, botId, groupChat, true, false);
    }

    private InboxConversation projectMessageWithoutPublish(
        ChatMessage chatMessage,
        ChatParticipant participant,
        String chatId,
        String botId,
        boolean groupChat,
        boolean preserveRebuildLock
    ) {
        return projectMessage(chatMessage, participant, null, chatId, botId, groupChat, preserveRebuildLock, true);
    }

    private InboxConversation projectMessage(
        ChatMessage chatMessage,
        ChatParticipant participant,
        InboxConversation existingConversation,
        String chatId,
        String botId,
        boolean groupChat,
        boolean preserveRebuildLock,
        boolean persist
    ) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        InboxConversation conversation = existingConversation != null
            ? existingConversation
            : inboxConversationRepository
                .findByConversationKeyAndTenantId(chatMessage.getConversationKey(), tenantId)
                .orElseGet(InboxConversation::new);

        conversation.setConversationKey(chatMessage.getConversationKey());
        conversation.setCustomerKey(chatMessage.getCustomerKey());
        conversation.setChatId(chatId);
        conversation.setBotId(botId);
        conversation.setConversationType(groupChat ? InboxConversationType.GROUP : InboxConversationType.PRIVATE);
        conversation.setTitle(resolveTitle(conversation, participant, groupChat));
        conversation.setAvatar(resolveAvatar(conversation, participant));
        if (!(preserveRebuildLock && Long.valueOf(-1L).equals(conversation.getProjectionUpdatedAt()))) {
            conversation.setProjectionUpdatedAt(System.currentTimeMillis());
        }

        if (shouldRefreshLastMessage(conversation, chatMessage)) {
            conversation.setLastMessageId(chatMessage.getId());
            conversation.setLastMessageAt(chatMessage.getOccurredAt());
            conversation.setLastMessagePreview(compactPreview(chatMessage.getTextContent()));
            conversation.setSubtitle(compactPreview(chatMessage.getTextContent()));
        }
        if (shouldIncrementUnreadCount(chatMessage)) {
            conversation.setUnreadCount((conversation.getUnreadCount() == null ? 0 : conversation.getUnreadCount()) + 1);
        }

        if (!persist) {
            return conversation;
        }

        InboxConversation saved = conversation.getId() == null ? inboxConversationRepository.save(conversation) : inboxConversationRepository.update(conversation);
        boolean profileVersionChanged = false;
        if (participant != null) {
            profileVersionChanged = inboxCustomerProfileService.upsertFromParticipant(participant).profileVersionChanged();
        }
        inboxSidebarRealtimeServiceProvider.get().onConversationProjected(chatMessage, saved, profileVersionChanged);
        return saved;
    }

    public InboxConversation getConversation(String conversationKey) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return inboxConversationRepository.findByConversationKeyAndTenantId(conversationKey, tenantId).orElse(null);
    }

    public boolean isManualTakeoverActive(String conversationKey, long now) {
        if (!inboxAccessGuard.isGatingEnabled()) {
            return false;
        }
        InboxConversation conversation = getConversation(conversationKey);
        if (conversation == null) {
            return false;
        }
        if (Long.valueOf(-1L).equals(conversation.getProjectionUpdatedAt())) {
            return true;
        }
        if (conversation.getServiceMode() != InboxServiceMode.MANUAL) {
            return false;
        }
        Long manualTakeoverUntil = conversation.getManualTakeoverUntil();
        return manualTakeoverUntil == null || manualTakeoverUntil > now;
    }

    private boolean shouldRefreshLastMessage(InboxConversation conversation, ChatMessage chatMessage) {
        return conversation.getLastMessageAt() == null || chatMessage.getOccurredAt() >= conversation.getLastMessageAt();
    }

    private boolean shouldIncrementUnreadCount(ChatMessage chatMessage) {
        return chatMessage.getDirection() == ChatMessageDirection.INBOUND
            && chatMessage.getSenderRole() == ChatSenderRole.CUSTOMER
            && !Boolean.TRUE.equals(chatMessage.getRecalled())
            && isUnreadEligibleMessageType(chatMessage.getMessageType());
    }

    private boolean isUnreadEligibleMessageType(ChatMessageType messageType) {
        return messageType == ChatMessageType.TEXT
            || messageType == ChatMessageType.IMAGE
            || messageType == ChatMessageType.VOICE
            || messageType == ChatMessageType.VIDEO
            || messageType == ChatMessageType.LINK
            || messageType == ChatMessageType.UNKNOWN;
    }

    private String resolveTitle(InboxConversation conversation, ChatParticipant participant, boolean groupChat) {
        if (conversation.getTitle() != null && !conversation.getTitle().isBlank() && participant == null) {
            return conversation.getTitle();
        }
        if (participant != null && participant.getDisplayName() != null && !participant.getDisplayName().isBlank()) {
            return participant.getDisplayName();
        }
        if (groupChat) {
            return firstNonBlank(conversation.getTitle(), conversation.getConversationKey(), "群聊会话");
        }
        return firstNonBlank(conversation.getTitle(), conversation.getCustomerKey(), conversation.getConversationKey(), "未命名会话");
    }

    private String resolveAvatar(InboxConversation conversation, ChatParticipant participant) {
        if (participant != null && participant.getAvatar() != null && !participant.getAvatar().isBlank()) {
            return participant.getAvatar();
        }
        return conversation.getAvatar();
    }

    private String compactPreview(String text) {
        if (text == null || text.isBlank()) {
            return "[空消息]";
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 120 ? normalized : normalized.substring(0, 117) + "...";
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
