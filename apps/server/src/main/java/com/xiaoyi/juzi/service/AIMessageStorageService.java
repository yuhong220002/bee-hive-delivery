package com.xiaoyi.juzi.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.entity.AIMessage;
import com.xiaoyi.juzi.repository.AIMessageRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class AIMessageStorageService {
    private final AIMessageRepository aiMessageRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public enum InboundClaimResult {
        NEW,
        DUPLICATE
    }

    public void storeUserMessage(String conversationId, String sessionId, String content, String externalMessageId) {
        AIMessage message = new AIMessage(conversationId, sessionId, AIMessage.AIRole.USER, content);
        message.setExternalMessageId(externalMessageId);
        message.setProcessedContent(content);
        aiMessageRepository.save(message);
    }

    public void storeImageMessage(String conversationId, String sessionId, String imageUrl, String description, String externalMessageId) {
        AIMessage message = new AIMessage(conversationId, sessionId, AIMessage.AIRole.USER, description);
        message.setExternalMessageId(externalMessageId);
        message.setMessageType("6");
        message.setOriginalContent(imageUrl);
        message.setProcessedContent(description);
        message.setContent(description);
        aiMessageRepository.save(message);
    }

    public InboundClaimResult claimIncomingUserMessage(
        String conversationId,
        String sessionId,
        String content,
        String externalMessageId
    ) {
        AIMessage message = new AIMessage(conversationId, sessionId, AIMessage.AIRole.USER, content);
        message.setExternalMessageId(externalMessageId);
        message.setProcessedContent(content);
        return saveInboundMessage(message, externalMessageId);
    }

    public InboundClaimResult claimIncomingImageMessage(
        String conversationId,
        String sessionId,
        String imageUrl,
        String description,
        String externalMessageId
    ) {
        AIMessage message = new AIMessage(conversationId, sessionId, AIMessage.AIRole.USER, description);
        message.setExternalMessageId(externalMessageId);
        message.setMessageType("6");
        message.setOriginalContent(imageUrl);
        message.setProcessedContent(description);
        message.setContent(description);
        return saveInboundMessage(message, externalMessageId);
    }

    public void storeAssistantMessage(
        String conversationId,
        String sessionId,
        String content,
        String modelUsed,
        Integer tokenCount,
        Double responseTime,
        Double confidenceScore
    ) {
        AIMessage message = new AIMessage(conversationId, sessionId, AIMessage.AIRole.ASSISTANT, content);
        message.setModelUsed(modelUsed);
        message.setTokenCount(tokenCount);
        message.setResponseTime(responseTime);
        message.setConfidenceScore(confidenceScore);
        message.markAsSuccess(responseTime);
        aiMessageRepository.save(message);
    }

    public void storeFailedAssistantMessage(String conversationId, String sessionId, String errorMessage) {
        AIMessage message = new AIMessage(conversationId, sessionId, AIMessage.AIRole.ASSISTANT, "");
        message.markAsFailed(errorMessage, null);
        aiMessageRepository.save(message);
    }

    private InboundClaimResult saveInboundMessage(AIMessage message, String externalMessageId) {
        try {
            aiMessageRepository.save(message);
            return InboundClaimResult.NEW;
        } catch (Exception e) {
            if (isDuplicateInboundMessage(e)) {
                log.info("inbound message duplicate ignored externalMessageId={}", externalMessageId);
                return InboundClaimResult.DUPLICATE;
            }
            throw e;
        }
    }

    private boolean isDuplicateInboundMessage(Throwable error) {
        Throwable current = error;
        while (current != null) {
            String className = current.getClass().getName();
            String message = current.getMessage();
            String normalizedMessage = message == null ? "" : message.toLowerCase(Locale.ROOT);
            boolean uniqueConstraintNamed = normalizedMessage.contains("uniq_ai_message_tenant_external_message");
            boolean externalMessageUnique = normalizedMessage.contains("external_message_id") && normalizedMessage.contains("unique");
            boolean constraintType = className.endsWith("ConstraintViolationException")
                || className.endsWith("SQLIntegrityConstraintViolationException");
            if (constraintType && (uniqueConstraintNamed || externalMessageUnique)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    public List<Map<String, String>> getRecentHistory(String conversationId, int maxMessages, String excludeExternalMessageId) {
        List<AIMessage> messages = aiMessageRepository.findTop100BySessionIdAndTenantIdOrderByTimestampDesc(
            conversationId,
            tenantContextAccessor.getTenantIdOrSystem()
        );
        List<AIMessage> selectedMessages = new ArrayList<>();
        int remaining = Math.max(maxMessages, 0);
        for (AIMessage message : messages) {
            if (remaining <= 0) {
                break;
            }
            if (excludeExternalMessageId != null
                && !excludeExternalMessageId.isBlank()
                && excludeExternalMessageId.equals(message.getExternalMessageId())) {
                continue;
            }
            String content = resolveHistoryContent(message);
            if (content == null || content.isBlank() || message.getRole() == null) {
                continue;
            }
            selectedMessages.add(message);
            remaining--;
        }

        List<Map<String, String>> history = new ArrayList<>();
        for (int i = selectedMessages.size() - 1; i >= 0; i--) {
            AIMessage message = selectedMessages.get(i);
            String content = resolveHistoryContent(message);
            Map<String, String> item = new HashMap<>();
            item.put("role", message.getRole().name().toLowerCase());
            item.put("content", content);
            history.add(item);
        }
        return history;
    }

    private String resolveHistoryContent(AIMessage message) {
        if ("6".equals(message.getMessageType())) {
            if (message.getProcessedContent() != null && !message.getProcessedContent().isBlank()) {
                return message.getProcessedContent();
            }
            return "[用户之前发送了一张图片]";
        }
        return message.getContent();
    }
}
