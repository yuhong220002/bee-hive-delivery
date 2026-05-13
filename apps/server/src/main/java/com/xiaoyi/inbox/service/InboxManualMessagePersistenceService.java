package com.xiaoyi.inbox.service;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxSendAttempt;
import com.xiaoyi.inbox.entity.InboxSendAttemptStatus;
import com.xiaoyi.inbox.repository.InboxSendAttemptRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class InboxManualMessagePersistenceService {
    private final TenantContextAccessor tenantContextAccessor;
    private final InboxSendAttemptRepository inboxSendAttemptRepository;
    private final ChatMessageService chatMessageService;
    private final InboxProjectionService inboxProjectionService;

    @jakarta.transaction.Transactional
    public LocalPersistenceResult completeSuccessfulSend(
        String attemptId,
        InboxConversation conversation,
        String operatorId,
        String text,
        String providerRequestId,
        long acceptedAt
    ) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        InboxSendAttempt attempt = inboxSendAttemptRepository.findByIdAndTenantId(attemptId, tenantId)
            .orElseThrow(() -> new IllegalStateException("发送尝试不存在或已被删除"));

        ChatMessage chatMessage = chatMessageService.storeOutboundAgentMessage(new ChatMessageService.StoreOutboundAgentMessageCommand(
            null,
            conversation.getConversationKey(),
            conversation.getCustomerKey(),
            operatorId,
            text,
            acceptedAt
        ));
        InboxConversation projectedConversation = inboxProjectionService.projectMessageWithoutPublish(
            chatMessage,
            null,
            conversation.getChatId(),
            conversation.getBotId(),
            conversation.getConversationType() == InboxConversationType.GROUP
        );

        attempt.setStatus(InboxSendAttemptStatus.SENT);
        attempt.setProviderRequestId(providerRequestId);
        attempt.setAcceptedAt(acceptedAt);
        attempt.setChatMessageId(chatMessage.getId());
        attempt.setSentAt(acceptedAt);
        attempt.setFailureCode(null);
        attempt.setFailureMessage(null);
        InboxSendAttempt persistedAttempt = inboxSendAttemptRepository.update(attempt);
        return new LocalPersistenceResult(persistedAttempt, chatMessage, projectedConversation);
    }

    public record LocalPersistenceResult(
        InboxSendAttempt attempt,
        ChatMessage chatMessage,
        InboxConversation conversation
    ) {
    }
}
