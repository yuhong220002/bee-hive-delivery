package com.xiaoyi.inbox.service;

import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.chat.repository.ChatParticipantRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.dto.InboxSendAttemptResponse;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxSendAttempt;
import com.xiaoyi.inbox.entity.InboxSendAttemptStatus;
import com.xiaoyi.inbox.exception.InboxConversationRebuildInProgressException;
import com.xiaoyi.inbox.repository.InboxConversationRepository;
import com.xiaoyi.inbox.repository.InboxSendAttemptRepository;
import com.xiaoyi.inbox.websocket.InboxMessagesWebSocketEventPublisher;
import com.xiaoyi.juzi.service.JuziMessageService;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import java.util.Locale;

import java.util.Optional;

@Singleton
@RequiredArgsConstructor
public class InboxManualMessageService {
    private static final String LOCAL_PERSIST_FAILED_CODE = "LOCAL_PERSIST_FAILED";
    private static final String LOCAL_PERSIST_FAILED_MESSAGE = "消息已发送到句子，但本地写入失败，请联系管理员处理对账";

    private final TenantContextAccessor tenantContextAccessor;
    private final InboxConversationRepository inboxConversationRepository;
    private final InboxSendAttemptRepository inboxSendAttemptRepository;
    private final ChatParticipantRepository chatParticipantRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final JuziWecomAccountBindingService juziWecomAccountBindingService;
    private final JuziMessageService juziMessageService;
    private final InboxManualMessagePersistenceService inboxManualMessagePersistenceService;
    private final InboxMessagesWebSocketEventPublisher inboxMessagesWebSocketEventPublisher;

    public InboxSendAttemptResponse sendText(String conversationKey, String operatorId, String idempotencyKey, String text) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        String normalizedIdempotencyKey = normalizeRequired(idempotencyKey, "Idempotency-Key 不能为空");
        String normalizedText = normalizeRequired(text, "发送内容不能为空");

        Optional<InboxSendAttempt> existing = inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId(
            conversationKey,
            normalizedIdempotencyKey,
            tenantId
        );
        if (existing.isPresent()) {
            return resolveExistingAttempt(existing.get());
        }

        InboxConversation conversation = requireConversation(conversationKey, tenantId);
        ensureNotRebuilding(conversation);
        ensureManual(conversation);

        InboxSendAttempt attempt = new InboxSendAttempt();
        attempt.setConversationKey(conversationKey);
        attempt.setCustomerKey(conversation.getCustomerKey());
        attempt.setOperatorId(operatorId);
        attempt.setIdempotencyKey(normalizedIdempotencyKey);
        attempt.setTextContent(normalizedText);
        attempt.setStatus(InboxSendAttemptStatus.PENDING);
        InboxSendAttempt savedAttempt;
        try {
            savedAttempt = inboxSendAttemptRepository.save(attempt);
        } catch (Exception e) {
            if (isDuplicateAttempt(e)) {
                InboxSendAttempt duplicate = inboxSendAttemptRepository.findByConversationKeyAndIdempotencyKeyAndTenantId(
                    conversationKey,
                    normalizedIdempotencyKey,
                    tenantId
                ).orElseThrow(() -> new IllegalStateException("幂等请求已存在但无法重新读取", e));
                return resolveExistingAttempt(duplicate);
            }
            throw e;
        }

        JuziMessageService.SendResult sendResult = sendByConversation(tenantId, conversation, normalizedText, normalizedIdempotencyKey);
        if (!sendResult.success()) {
            InboxSendAttempt failedAttempt = markAttemptFailed(savedAttempt, sendResult.errorCode(), sendResult.errorMessage());
            inboxMessagesWebSocketEventPublisher.publishSendStatusChanged(failedAttempt);
            throw new InboxManualMessageSendException(
                sendResult.errorCode(),
                sendResult.errorMessage() == null ? "消息发送失败" : sendResult.errorMessage()
            );
        }

        long now = System.currentTimeMillis();
        try {
            InboxManualMessagePersistenceService.LocalPersistenceResult persistenceResult = inboxManualMessagePersistenceService.completeSuccessfulSend(
                savedAttempt.getId(),
                conversation,
                operatorId,
                normalizedText,
                sendResult.requestId(),
                now
            );
            inboxMessagesWebSocketEventPublisher.publishMessageCreated(persistenceResult.chatMessage());
            inboxMessagesWebSocketEventPublisher.publishConversationUpdated(persistenceResult.conversation());
            InboxSendAttempt persistedAttempt = persistenceResult.attempt();
            inboxMessagesWebSocketEventPublisher.publishSendStatusChanged(persistedAttempt);
            return InboxSendAttemptResponse.from(persistedAttempt);
        } catch (Exception e) {
            savedAttempt.setProviderRequestId(sendResult.requestId());
            savedAttempt.setAcceptedAt(now);
            savedAttempt.setChatMessageId(null);
            savedAttempt.setSentAt(null);
            InboxSendAttempt failedAttempt = markAttemptFailed(savedAttempt, LOCAL_PERSIST_FAILED_CODE, e.getMessage());
            inboxMessagesWebSocketEventPublisher.publishSendStatusChanged(failedAttempt);
            throw new InboxManualMessageSendException(LOCAL_PERSIST_FAILED_CODE, LOCAL_PERSIST_FAILED_MESSAGE);
        }
    }

    @jakarta.transaction.Transactional
    public void handleSendResult(String tenantId, String providerRequestId, String providerMessageId, boolean success, String failureCode, String failureMessage, Long timestamp) {
        if (providerRequestId == null || providerRequestId.isBlank()) {
            return;
        }

        InboxSendAttempt attempt = inboxSendAttemptRepository.findByProviderRequestIdAndTenantId(providerRequestId.trim(), tenantId).orElse(null);
        if (attempt == null) {
            return;
        }
        if (attempt.getStatus() == InboxSendAttemptStatus.SENT
            || attempt.getStatus() == InboxSendAttemptStatus.FAILED
            || attempt.getStatus() == InboxSendAttemptStatus.ACCEPTED) {
            reconcileCallbackForTerminalAttempt(tenantId, attempt, providerMessageId, success);
            return;
        }

        if (!success) {
            InboxSendAttempt failedAttempt = markAttemptFailed(attempt, failureCode, failureMessage);
            inboxMessagesWebSocketEventPublisher.publishSendStatusChanged(failedAttempt);
            return;
        }

        if (providerMessageId == null || providerMessageId.isBlank()) {
            return;
        }

        attempt.setProviderMessageId(providerMessageId.trim());
        attempt.setFailureCode(null);
        attempt.setFailureMessage(null);
        InboxSendAttempt updatedAttempt = inboxSendAttemptRepository.update(attempt);
        inboxMessagesWebSocketEventPublisher.publishSendStatusChanged(updatedAttempt);

        if (attempt.getChatMessageId() == null || attempt.getChatMessageId().isBlank()) {
            return;
        }

        chatMessageRepository.findByIdAndTenantId(attempt.getChatMessageId(), tenantId).ifPresent(message -> {
            if (message.getProviderMessageId() == null || message.getProviderMessageId().isBlank()) {
                message.setProviderMessageId(providerMessageId.trim());
                chatMessageRepository.update(message);
            }
        });
    }

    private InboxSendAttemptResponse resolveExistingAttempt(InboxSendAttempt attempt) {
        if (attempt.getStatus() == InboxSendAttemptStatus.FAILED) {
            throw new InboxManualMessageSendException(
                attempt.getFailureCode(),
                attempt.getFailureMessage() == null ? "消息发送失败" : attempt.getFailureMessage()
            );
        }
        if (attempt.getStatus() == InboxSendAttemptStatus.ACCEPTED) {
            throw new InboxManualMessageSendException(LOCAL_PERSIST_FAILED_CODE, LOCAL_PERSIST_FAILED_MESSAGE);
        }
        return InboxSendAttemptResponse.from(attempt);
    }

    private void reconcileCallbackForTerminalAttempt(String tenantId, InboxSendAttempt attempt, String providerMessageId, boolean success) {
        if (attempt.getStatus() == InboxSendAttemptStatus.SENT && success && providerMessageId != null && !providerMessageId.isBlank()) {
            attempt.setProviderMessageId(providerMessageId.trim());
            InboxSendAttempt updatedAttempt = inboxSendAttemptRepository.update(attempt);
            inboxMessagesWebSocketEventPublisher.publishSendStatusChanged(updatedAttempt);
            if (attempt.getChatMessageId() != null && !attempt.getChatMessageId().isBlank()) {
                chatMessageRepository.findByIdAndTenantId(attempt.getChatMessageId(), tenantId).ifPresent(message -> {
                    if (message.getProviderMessageId() == null || message.getProviderMessageId().isBlank()) {
                        message.setProviderMessageId(providerMessageId.trim());
                        chatMessageRepository.update(message);
                    }
                });
            }
            return;
        }
    }

    private InboxSendAttempt markAttemptFailed(InboxSendAttempt attempt, String failureCode, String failureMessage) {
        attempt.setStatus(InboxSendAttemptStatus.FAILED);
        attempt.setFailureCode(truncateCode(failureCode));
        attempt.setFailureMessage(truncate(failureMessage));
        return inboxSendAttemptRepository.update(attempt);
    }

    private JuziMessageService.SendResult sendByConversation(String tenantId, InboxConversation conversation, String text, String externalRequestId) {
        JuziWecomAccountBindingService.BindingTarget bindingTarget = juziWecomAccountBindingService
            .resolveBinding(tenantId, conversation.getBotId())
            .orElseThrow(() -> new InboxManualMessageSendException("JUZI_BINDING_MISSING", "未找到当前会话对应的句子托管账号绑定"));

        boolean groupChat = conversation.getConversationType() == InboxConversationType.GROUP;
        if (groupChat) {
            return juziMessageService.sendGroupMessageWithResult(conversation.getChatId(), text, bindingTarget.tokenValue(), externalRequestId);
        }

        ChatParticipant participant = chatParticipantRepository.findByCustomerKeyAndTenantId(conversation.getCustomerKey(), tenantId)
            .orElseThrow(() -> new InboxManualMessageSendException("CHAT_PARTICIPANT_MISSING", "未找到会话对应的客户标识"));
        if (bindingTarget.wecomUserId() == null || bindingTarget.wecomUserId().isBlank()) {
            throw new InboxManualMessageSendException("JUZI_WECOM_USER_MISSING", "当前托管账号缺少企微成员标识");
        }
        if (participant.getExternalUserId() == null || participant.getExternalUserId().isBlank()) {
            throw new InboxManualMessageSendException("CHAT_PARTICIPANT_EXTERNAL_USER_MISSING", "当前会话缺少 externalUserId，无法执行私聊发送");
        }
        return juziMessageService.sendMessageByWecomWithResult(
            bindingTarget.wecomUserId(),
            participant.getExternalUserId(),
            text,
            bindingTarget.tokenValue(),
            externalRequestId
        );
    }

    private InboxConversation requireConversation(String conversationKey, String tenantId) {
        return inboxConversationRepository.findByConversationKeyAndTenantId(conversationKey, tenantId)
            .orElseThrow(() -> new IllegalArgumentException("会话不存在"));
    }

    private void ensureNotRebuilding(InboxConversation conversation) {
        if (conversation.getProjectionUpdatedAt() != null && conversation.getProjectionUpdatedAt() == -1L) {
            throw new InboxConversationRebuildInProgressException("会话状态恢复中，请稍后重试");
        }
    }

    private void ensureManual(InboxConversation conversation) {
        if (conversation.getServiceMode() != com.xiaoyi.inbox.entity.InboxServiceMode.MANUAL) {
            throw new InboxConversationService.InboxConversationConflictException("当前会话仍处于 AI 接管中，请先切换为人工接管");
        }
    }

    private String normalizeRequired(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private String truncate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        return normalized.length() <= 500 ? normalized : normalized.substring(0, 500);
    }

    private String truncateCode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        return normalized.length() <= 64 ? normalized : normalized.substring(0, 64);
    }

    private boolean isDuplicateAttempt(Throwable error) {
        Throwable current = error;
        while (current != null) {
            String className = current.getClass().getName();
            String message = current.getMessage();
            String normalizedMessage = message == null ? "" : message.toLowerCase(Locale.ROOT);
            boolean constraintNamed = normalizedMessage.contains("uniq_inbox_send_attempt_tenant_conversation_key");
            boolean constraintType = className.endsWith("ConstraintViolationException")
                || className.endsWith("SQLIntegrityConstraintViolationException");
            if (constraintNamed && constraintType) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    public static final class InboxManualMessageSendException extends RuntimeException {
        private final String errorCode;

        public InboxManualMessageSendException(String errorCode, String message) {
            super(message);
            this.errorCode = errorCode;
        }

        public String getErrorCode() {
            return errorCode;
        }
    }
}
