package com.xiaoyi.chat.service;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.enums.JuziMessageType;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class ChatMessageService {
    private static final String JUZI_PROVIDER = "JUZI";
    private static final String INTERNAL_AI_PROVIDER = "INTERNAL_AI";

    private final ChatMessageRepository chatMessageRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public StoreResult storeInboundJuziMessage(StoreInboundJuziMessageCommand command) {
        ChatMessage message = new ChatMessage();
        message.setProvider(JUZI_PROVIDER);
        message.setProviderMessageId(command.providerMessageId());
        message.setConversationKey(command.conversationKey());
        message.setCustomerKey(command.customerKey());
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(resolveInboundSenderRole(command.juziMessageType(), command.coworker()));
        message.setSenderName(command.senderName());
        message.setMessageType(mapJuziMessageType(command.juziMessageType()));
        message.setTextContent(command.textContent());
        message.setStructuredContentJson(command.structuredContentJson());
        message.setMediaJson(command.mediaJson());
        message.setSourceCode(command.sourceCode());
        message.setOccurredAt(command.occurredAt());
        message.setRecalled(false);
        message.setRecalledTargetProviderMessageId(command.recalledTargetProviderMessageId());
        message.setRawEventId(command.rawEventId());
        try {
            ChatMessage saved = chatMessageRepository.save(message);
            if (saved.getMessageType() == ChatMessageType.RECALL) {
                markRecalled(command.providerMessageId(), command.recalledTargetProviderMessageId());
            }
            return new StoreResult(PersistStatus.NEW, saved);
        } catch (Exception e) {
            if (isDuplicateMessage(e)) {
                log.info("chat message duplicate ignored providerMessageId={}", command.providerMessageId());
                String tenantId = tenantContextAccessor.getRequiredTenantId();
                ChatMessage existing = chatMessageRepository.findByProviderAndProviderMessageIdAndTenantId(
                    JUZI_PROVIDER, command.providerMessageId(), tenantId
                ).orElse(message);
                return new StoreResult(PersistStatus.DUPLICATE, existing);
            }
            throw e;
        }
    }

    private boolean isDuplicateMessage(Throwable error) {
        Throwable current = error;
        while (current != null) {
            String className = current.getClass().getName();
            String msg = current.getMessage();
            String normalizedMessage = msg == null ? "" : msg.toLowerCase(Locale.ROOT);
            boolean constraintNamed = normalizedMessage.contains("uniq_chat_message_tenant_provider_message");
            boolean constraintType = className.endsWith("ConstraintViolationException")
                || className.endsWith("SQLIntegrityConstraintViolationException");
            if (constraintType && constraintNamed) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    public ChatMessage storeOutboundAiMessage(StoreOutboundAiMessageCommand command) {
        ChatMessage message = new ChatMessage();
        message.setProvider(INTERNAL_AI_PROVIDER);
        message.setProviderMessageId(command.providerMessageId());
        message.setConversationKey(command.conversationKey());
        message.setCustomerKey(command.customerKey());
        message.setDirection(ChatMessageDirection.OUTBOUND);
        message.setSenderRole(ChatSenderRole.AI);
        message.setSenderName(command.senderName());
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(command.textContent());
        message.setOccurredAt(command.occurredAt());
        message.setRecalled(false);
        message.setRawEventId(command.rawEventId());
        return chatMessageRepository.save(message);
    }

    public ChatMessage storeOutboundAgentMessage(StoreOutboundAgentMessageCommand command) {
        ChatMessage message = new ChatMessage();
        message.setProvider(JUZI_PROVIDER);
        message.setProviderMessageId(command.providerMessageId());
        message.setConversationKey(command.conversationKey());
        message.setCustomerKey(command.customerKey());
        message.setDirection(ChatMessageDirection.OUTBOUND);
        message.setSenderRole(ChatSenderRole.AGENT);
        message.setSenderName(command.senderName());
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(command.textContent());
        message.setOccurredAt(command.occurredAt());
        message.setRecalled(false);
        return chatMessageRepository.save(message);
    }

    public List<Map<String, String>> getRecentPromptHistory(
        String conversationKey,
        int maxMessages,
        String excludeProviderMessageId
    ) {
        if (maxMessages <= 0) {
            return List.of();
        }

        String tenantId = tenantContextAccessor.getRequiredTenantId();
        List<ChatMessage> messages = chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc(
            conversationKey,
            tenantId
        );
        List<ChatMessage> eligibleMessages = new ArrayList<>();
        for (ChatMessage message : messages) {
            if (!shouldIncludeInPromptHistory(message, excludeProviderMessageId)) {
                continue;
            }
            eligibleMessages.add(message);
        }

        int limit = Math.min(maxMessages, eligibleMessages.size());
        List<ChatMessage> selectedMessages = new ArrayList<>(eligibleMessages.subList(0, limit));
        Collections.reverse(selectedMessages);

        List<Map<String, String>> history = new ArrayList<>();
        for (ChatMessage message : selectedMessages) {
            Map<String, String> item = new HashMap<>();
            item.put("role", mapPromptRole(message.getSenderRole()));
            item.put("content", message.getTextContent());
            history.add(item);
        }
        return history;
    }

    public void markRecalled(String providerMessageId, String recalledTargetProviderMessageId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        String targetProviderMessageId = recalledTargetProviderMessageId != null && !recalledTargetProviderMessageId.isBlank()
            ? recalledTargetProviderMessageId
            : providerMessageId;
        if (targetProviderMessageId == null || targetProviderMessageId.isBlank()) {
            return;
        }
        chatMessageRepository.findByProviderAndProviderMessageIdAndTenantId(JUZI_PROVIDER, targetProviderMessageId, tenantId).ifPresent(message -> {
            message.setRecalled(true);
            chatMessageRepository.update(message);
        });
    }

    private boolean shouldIncludeInPromptHistory(ChatMessage message, String excludeProviderMessageId) {
        if (message == null || message.getSenderRole() == null) {
            return false;
        }
        if (message.getTextContent() == null || message.getTextContent().isBlank()) {
            return false;
        }
        if (Boolean.TRUE.equals(message.getRecalled())) {
            return false;
        }
        if (excludeProviderMessageId != null
            && !excludeProviderMessageId.isBlank()
            && excludeProviderMessageId.equals(message.getProviderMessageId())) {
            return false;
        }
        if (message.getMessageType() == ChatMessageType.RECALL) {
            return false;
        }
        return isPromptEligibleRoleAndType(message);
    }

    private boolean isPromptEligibleRoleAndType(ChatMessage message) {
        if (message.getSenderRole() == ChatSenderRole.CUSTOMER) {
            return message.getMessageType() == ChatMessageType.TEXT
                || message.getMessageType() == ChatMessageType.VOICE
                || message.getMessageType() == ChatMessageType.IMAGE;
        }
        if (message.getSenderRole() == ChatSenderRole.AI) {
            return message.getMessageType() == ChatMessageType.TEXT;
        }
        return false;
    }

    private String mapPromptRole(ChatSenderRole senderRole) {
        return senderRole == ChatSenderRole.AI ? "assistant" : "user";
    }

    private ChatMessageType mapJuziMessageType(JuziMessageType juziMessageType) {
        if (juziMessageType == null) {
            return ChatMessageType.UNKNOWN;
        }
        return switch (juziMessageType) {
            case TEXT -> ChatMessageType.TEXT;
            case IMAGE -> ChatMessageType.IMAGE;
            case VOICE -> ChatMessageType.VOICE;
            case VIDEO, VIDEO_FEED -> ChatMessageType.VIDEO;
            case LINK, WEAPP -> ChatMessageType.LINK;
            case RECALL -> ChatMessageType.RECALL;
            case SYSTEM, WECHAT_SYSTEM, APP, GROUP_INVITE -> ChatMessageType.SYSTEM;
            default -> ChatMessageType.UNKNOWN;
        };
    }

    private ChatSenderRole resolveInboundSenderRole(JuziMessageType juziMessageType, boolean coworker) {
        if (juziMessageType == JuziMessageType.RECALL
            || juziMessageType == JuziMessageType.SYSTEM
            || juziMessageType == JuziMessageType.WECHAT_SYSTEM
            || juziMessageType == JuziMessageType.APP
            || juziMessageType == JuziMessageType.GROUP_INVITE) {
            return ChatSenderRole.SYSTEM;
        }
        if (coworker) {
            return ChatSenderRole.AGENT;
        }
        return ChatSenderRole.CUSTOMER;
    }

    public enum PersistStatus {
        NEW,
        DUPLICATE
    }

    public record StoreResult(PersistStatus status, ChatMessage chatMessage) {
    }

    public record StoreInboundJuziMessageCommand(
        String providerMessageId,
        String conversationKey,
        String customerKey,
        String senderName,
        JuziMessageType juziMessageType,
        String textContent,
        String structuredContentJson,
        String mediaJson,
        String sourceCode,
        Long occurredAt,
        String rawEventId,
        boolean coworker,
        String recalledTargetProviderMessageId
    ) {
    }

    public record StoreOutboundAiMessageCommand(
        String providerMessageId,
        String conversationKey,
        String customerKey,
        String senderName,
        String textContent,
        Long occurredAt,
        String rawEventId
    ) {
    }

    public record StoreOutboundAgentMessageCommand(
        String providerMessageId,
        String conversationKey,
        String customerKey,
        String senderName,
        String textContent,
        Long occurredAt
    ) {
    }
}
