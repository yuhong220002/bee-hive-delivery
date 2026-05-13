package com.xiaoyi.chat.service;

import com.xiaoyi.chat.entity.ChatEvent;
import com.xiaoyi.chat.entity.ChatEventCategory;
import com.xiaoyi.chat.entity.ChatEventProcessingStatus;
import com.xiaoyi.chat.repository.ChatEventRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Locale;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class ChatEventService {
    private static final String JUZI_PROVIDER = "JUZI";

    private final ChatEventRepository chatEventRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public StoreResult storeRawJuziMessageEvent(StoreRawJuziEventCommand command) {
        ChatEvent chatEvent = new ChatEvent();
        chatEvent.setProvider(JUZI_PROVIDER);
        chatEvent.setProviderEventId(command.providerEventId());
        chatEvent.setEventCategory(command.eventCategory());
        chatEvent.setEventType(command.eventType());
        chatEvent.setChatId(command.chatId());
        chatEvent.setBotId(command.botId());
        chatEvent.setContactId(command.contactId());
        chatEvent.setExternalUserId(command.externalUserId());
        chatEvent.setChatExternalUserId(command.chatExternalUserId());
        chatEvent.setRoomId(command.roomId());
        chatEvent.setRoomWecomChatId(command.roomWecomChatId());
        chatEvent.setOccurredAt(command.occurredAt());
        chatEvent.setReceivedAt(command.receivedAt());
        chatEvent.setPayloadJson(command.payloadJson());
        chatEvent.setDedupeKey(command.dedupeKey());
        chatEvent.setProcessingStatus(ChatEventProcessingStatus.RECEIVED);
        try {
            return new StoreResult(PersistStatus.NEW, chatEventRepository.save(chatEvent));
        } catch (Exception e) {
            if (isDuplicateEvent(e)) {
                log.info("chat event duplicate ignored providerEventId={}", command.providerEventId());
                String tenantId = tenantContextAccessor.getRequiredTenantId();
                ChatEvent existing = chatEventRepository.findByProviderAndProviderEventIdAndTenantId(
                    JUZI_PROVIDER, command.providerEventId(), tenantId
                ).orElse(chatEvent);
                return new StoreResult(PersistStatus.DUPLICATE, existing);
            }
            throw e;
        }
    }

    private boolean isDuplicateEvent(Throwable error) {
        Throwable current = error;
        while (current != null) {
            String className = current.getClass().getName();
            String message = current.getMessage();
            String normalizedMessage = message == null ? "" : message.toLowerCase(Locale.ROOT);
            boolean constraintNamed = normalizedMessage.contains("uniq_chat_event_tenant_provider_event");
            boolean constraintType = className.endsWith("ConstraintViolationException")
                || className.endsWith("SQLIntegrityConstraintViolationException");
            if (constraintType && constraintNamed) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    public void markNormalized(String chatEventId) {
        updateProcessingStatus(chatEventId, ChatEventProcessingStatus.NORMALIZED);
    }

    public void markFailed(String chatEventId) {
        updateProcessingStatus(chatEventId, ChatEventProcessingStatus.FAILED);
    }

    private void updateProcessingStatus(String chatEventId, ChatEventProcessingStatus status) {
        if (chatEventId == null || chatEventId.isBlank()) {
            return;
        }
        chatEventRepository.findById(chatEventId).ifPresent(chatEvent -> {
            chatEvent.setProcessingStatus(status);
            chatEventRepository.update(chatEvent);
        });
    }

    public enum PersistStatus {
        NEW,
        DUPLICATE
    }

    public record StoreResult(PersistStatus status, ChatEvent chatEvent) {
    }

    public record StoreRawJuziEventCommand(
        String providerEventId,
        ChatEventCategory eventCategory,
        String eventType,
        String chatId,
        String botId,
        String contactId,
        String externalUserId,
        String chatExternalUserId,
        String roomId,
        String roomWecomChatId,
        Long occurredAt,
        Long receivedAt,
        String payloadJson,
        String dedupeKey
    ) {
    }
}
