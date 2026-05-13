package com.xiaoyi.inbox.service;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.chat.repository.ChatParticipantRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.dto.ChatMessageListResponse;
import com.xiaoyi.inbox.dto.ChatMessageResponse;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxConversationActionType;
import com.xiaoyi.inbox.entity.InboxConversationStateLog;
import com.xiaoyi.inbox.entity.InboxConversationType;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.exception.InboxConversationRebuildInProgressException;
import com.xiaoyi.inbox.repository.InboxConversationRepository;
import com.xiaoyi.inbox.repository.InboxConversationStateLogRepository;
import com.xiaoyi.inbox.sidebar.InboxSidebarRealtimeService;
import com.xiaoyi.inbox.websocket.InboxMessagesWebSocketEventPublisher;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.model.Sort;
import jakarta.inject.Provider;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class InboxConversationService {
    private static final int TIMELINE_LIMIT = 200;

    private final ChatMessageRepository chatMessageRepository;
    private final ChatParticipantRepository chatParticipantRepository;
    private final InboxConversationRepository inboxConversationRepository;
    private final InboxConversationStateLogRepository inboxConversationStateLogRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final ObjectMapper objectMapper;
    private final EntityManager entityManager;
    private final InboxMessagesWebSocketEventPublisher inboxMessagesWebSocketEventPublisher;
    private final InboxProjectionService inboxProjectionService;
    private final Provider<InboxSidebarRealtimeService> inboxSidebarRealtimeServiceProvider;

    public Page<InboxConversation> list(
        Integer page,
        Integer size,
        InboxQueueType queueType,
        InboxServiceMode serviceMode,
        Boolean intentFlagged,
        Boolean riskFlagged,
        String keyword
    ) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        int pageNo = page == null || page < 0 ? 0 : page;
        int pageSize = size == null || size <= 0 ? 20 : Math.min(size, 200);
        return inboxConversationRepository.search(
            tenantId,
            queueType,
            serviceMode,
            intentFlagged,
            riskFlagged,
            toKeywordPattern(keyword),
            Pageable.from(pageNo, pageSize)
        );
    }

    public InboxConversation getByConversationKey(String conversationKey) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return inboxConversationRepository.findByConversationKeyAndTenantId(conversationKey, tenantId).orElse(null);
    }

    public List<InboxConversationStateLog> listStateLogs(String conversationKey) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return inboxConversationStateLogRepository.findTop50ByConversationKeyAndTenantIdOrderByCreatedTimeDesc(conversationKey, tenantId);
    }

    public ChatMessageListResponse listMessages(String conversationKey) {
        requireConversation(conversationKey);
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        List<ChatMessage> latestVisibleMessages = chatMessageRepository
            .findByConversationKeyAndTenantIdAndRecalledFalse(
                conversationKey,
                tenantId,
                Pageable.from(
                    0,
                    TIMELINE_LIMIT + 1,
                    Sort.of(
                        Sort.Order.desc("occurredAt"),
                        Sort.Order.desc("id")
                    )
                )
            );

        boolean hasMore = latestVisibleMessages.size() > TIMELINE_LIMIT;
        int itemCount = Math.min(latestVisibleMessages.size(), TIMELINE_LIMIT);
        List<ChatMessageResponse> items = new ArrayList<>(itemCount);
        for (ChatMessage message : latestVisibleMessages.subList(0, itemCount)) {
            items.add(ChatMessageResponse.from(message));
        }
        Collections.reverse(items);
        return new ChatMessageListResponse(items, hasMore);
    }

    @Transactional
    public InboxConversation takeOver(String conversationKey, String operatorId, Long manualTakeoverUntil, String reason) {
        return applyStateChange(
            conversationKey,
            operatorId,
            reason,
            InboxConversationActionType.TAKEOVER,
            conversation -> {
                conversation.setServiceMode(InboxServiceMode.MANUAL);
                conversation.setQueueType(InboxQueueType.MANUAL_QUEUE);
                conversation.setAssignedAgentId(operatorId);
                conversation.setManualTakeoverUntil(manualTakeoverUntil);
            }
        );
    }

    @Transactional
    public InboxConversation release(String conversationKey, String operatorId, String reason) {
        return applyStateChange(
            conversationKey,
            operatorId,
            reason,
            InboxConversationActionType.RELEASE,
            conversation -> {
                conversation.setServiceMode(InboxServiceMode.AI);
                conversation.setQueueType(InboxQueueType.AI_QUEUE);
                conversation.setAssignedAgentId(null);
                conversation.setManualTakeoverUntil(null);
            }
        );
    }

    @Transactional
    public InboxConversation setPinned(String conversationKey, boolean pinned, String operatorId, String reason) {
        return applyStateChange(
            conversationKey,
            operatorId,
            reason,
            pinned ? InboxConversationActionType.PIN : InboxConversationActionType.UNPIN,
            conversation -> conversation.setPinned(pinned)
        );
    }

    @Transactional
    public InboxConversation setBlacklisted(String conversationKey, boolean blacklisted, String operatorId, String reason) {
        return applyStateChange(
            conversationKey,
            operatorId,
            reason,
            blacklisted ? InboxConversationActionType.BLACKLIST : InboxConversationActionType.UNBLACKLIST,
            conversation -> conversation.setQueueType(blacklisted ? InboxQueueType.BLACKLIST : resolveQueueTypeFromServiceMode(conversation.getServiceMode()))
        );
    }

    @Transactional
    public InboxConversation markAsRead(String conversationKey, String operatorId) {
        InboxConversation conversation = requireConversation(conversationKey);
        ensureNotRebuilding(conversation);
        int oldUnreadCount = conversation.getUnreadCount() == null ? 0 : conversation.getUnreadCount();
        int newUnreadCount = 0;
        InboxConversation updated = conversation;
        if (oldUnreadCount != 0) {
            long affectedRows = inboxConversationRepository.updateUnreadCountIfUnchanged(
                conversation.getId(),
                tenantContextAccessor.getRequiredTenantId(),
                oldUnreadCount,
                newUnreadCount,
                conversation.getProjectionUpdatedAt(),
                LocalDateTime.now()
            );
            if (affectedRows > 0) {
                entityManager.clear();
                updated = requireConversation(conversationKey);
            } else {
                entityManager.clear();
                updated = requireConversation(conversationKey);
                ensureNotRebuilding(updated);
                newUnreadCount = updated.getUnreadCount() == null ? 0 : updated.getUnreadCount();
            }
        }
        long timestamp = System.currentTimeMillis();
        log.info(
            "inbox conversation marked as read conversationKey={} operatorId={} oldUnreadCount={} newUnreadCount={} timestamp={}",
            conversationKey,
            operatorId,
            oldUnreadCount,
            newUnreadCount,
            timestamp
        );
        if (oldUnreadCount != 0 && updated.getUnreadCount() != null && updated.getUnreadCount() == 0) {
            inboxMessagesWebSocketEventPublisher.publishConversationUpdated(updated);
        }
        return updated;
    }

    public InboxConversation rebuildConversation(String conversationKey) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        InboxConversation original = requireConversation(conversationKey);
        ensureNotRebuilding(original);

        long expectedProjectionUpdatedAt = requireProjectionVersion(original);
        long affectedRows = inboxConversationRepository.updateProjectionUpdatedAtIfUnchanged(
            original.getId(),
            tenantId,
            expectedProjectionUpdatedAt,
            -1L,
            LocalDateTime.now()
        );
        if (affectedRows == 0) {
            InboxConversation latest = requireConversation(conversationKey);
            ensureNotRebuilding(latest);
            throw new InboxConversationConflictException("会话状态冲突，请刷新后重试");
        }

        try {
            InboxConversation rebuilt = createRebuildBaseline(original);
            Map<String, ChatParticipant> participantCache = new HashMap<>();
            List<ChatMessage> messages = chatMessageRepository.findByConversationKeyAndTenantIdOrderByOccurredAtAsc(conversationKey, tenantId);
            for (ChatMessage message : messages) {
                ChatParticipant participant = resolveParticipant(message.getCustomerKey(), tenantId, participantCache);
                rebuilt = inboxProjectionService.projectMessageOntoConversationDuringRebuild(
                    message,
                    participant,
                    rebuilt,
                    original.getChatId(),
                    original.getBotId(),
                    original.getConversationType() == InboxConversationType.GROUP
                );
            }

            for (InboxConversationStateLog stateLog : inboxConversationStateLogRepository.findByConversationKeyAndTenantIdOrderByCreatedTimeAscIdAsc(conversationKey, tenantId)) {
                applyRebuildState(rebuilt, stateLog);
            }

            InboxConversation lockedConversation = requireConversation(conversationKey);
            ensureRebuildInProgress(lockedConversation);
            rebuilt.setProjectionUpdatedAt(nextProjectionVersion(expectedProjectionUpdatedAt));
            inboxConversationRepository.update(rebuilt);

            InboxConversation updated = requireConversation(conversationKey);
            inboxMessagesWebSocketEventPublisher.publishConversationUpdated(updated);
            return updated;
        } catch (RuntimeException e) {
            restoreRebuildLock(original, tenantId);
            throw e;
        }
    }

    private InboxConversation requireConversation(String conversationKey) {
        InboxConversation conversation = getByConversationKey(conversationKey);
        if (conversation == null) {
            throw new IllegalArgumentException("会话不存在");
        }
        return conversation;
    }

    private void restoreRebuildLock(InboxConversation original, String tenantId) {
        long restoredRows = inboxConversationRepository.restoreProjectionUpdatedAtIfLocked(
            original.getId(),
            tenantId,
            -1L,
            original.getProjectionUpdatedAt(),
            original.getUpdatedTime()
        );
        if (restoredRows > 0) {
            return;
        }
        InboxConversation latest = getByConversationKey(original.getConversationKey());
        if (latest != null && latest.getProjectionUpdatedAt() != null && latest.getProjectionUpdatedAt().equals(original.getProjectionUpdatedAt())) {
            return;
        }
        throw new IllegalStateException("会话状态恢复失败");
    }

    private InboxConversation createRebuildBaseline(InboxConversation original) {
        InboxConversation baseline = new InboxConversation();
        baseline.setId(original.getId());
        baseline.setTenantId(original.getTenantId());
        baseline.setCreatedTime(original.getCreatedTime());
        baseline.setUpdatedTime(original.getUpdatedTime());
        baseline.setConversationKey(original.getConversationKey());
        baseline.setCustomerKey(original.getCustomerKey());
        baseline.setChatId(original.getChatId());
        baseline.setBotId(original.getBotId());
        baseline.setConversationType(original.getConversationType() == null ? InboxConversationType.PRIVATE : original.getConversationType());
        baseline.setPinned(false);
        baseline.setServiceMode(InboxServiceMode.AI);
        baseline.setQueueType(InboxQueueType.AI_QUEUE);
        baseline.setUnreadCount(0);
        baseline.setProjectionUpdatedAt(-1L);
        baseline.setRiskFlagsJson(original.getRiskFlagsJson());
        baseline.setIntentFlagsJson(original.getIntentFlagsJson());
        return baseline;
    }

    private ChatParticipant resolveParticipant(
        String customerKey,
        String tenantId,
        Map<String, ChatParticipant> participantCache
    ) {
        if (customerKey == null || customerKey.isBlank()) {
            return null;
        }
        if (participantCache.containsKey(customerKey)) {
            return participantCache.get(customerKey);
        }
        ChatParticipant participant = chatParticipantRepository.findByCustomerKeyAndTenantId(customerKey, tenantId).orElse(null);
        participantCache.put(customerKey, participant);
        return participant;
    }

    private void applyRebuildState(InboxConversation conversation, InboxConversationStateLog stateLog) {
        Map<String, Object> state = readRequiredAfterState(stateLog.getAfterStateJson());
        conversation.setServiceMode(parseEnum(state, "serviceMode", InboxServiceMode.class));
        conversation.setQueueType(parseEnum(state, "queueType", InboxQueueType.class));
        conversation.setPinned(parseBoolean(state, "pinned"));
        conversation.setAssignedAgentId(parseNullableString(state, "assignedAgentId"));
        conversation.setManualTakeoverUntil(parseNullableLong(state, "manualTakeoverUntil"));
    }

    private Map<String, Object> readRequiredAfterState(String afterStateJson) {
        try {
            Map<String, Object> state = objectMapper.readValue(afterStateJson, new TypeReference<Map<String, Object>>() {
            });
            requireField(state, "serviceMode");
            requireField(state, "queueType");
            requireField(state, "pinned");
            requireField(state, "assignedAgentId");
            requireField(state, "manualTakeoverUntil");
            return state;
        } catch (Exception e) {
            throw new IllegalStateException("会话状态日志损坏，无法重建", e);
        }
    }

    private void requireField(Map<String, Object> state, String fieldName) {
        if (state == null || !state.containsKey(fieldName)) {
            throw new IllegalStateException("会话状态日志缺少必要字段: " + fieldName);
        }
    }

    private <T extends Enum<T>> T parseEnum(Map<String, Object> state, String fieldName, Class<T> enumType) {
        Object rawValue = state.get(fieldName);
        if (!(rawValue instanceof String stringValue) || stringValue.isBlank()) {
            throw new IllegalStateException("会话状态日志字段非法: " + fieldName);
        }
        try {
            return Enum.valueOf(enumType, stringValue.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("会话状态日志字段非法: " + fieldName, e);
        }
    }

    private Boolean parseBoolean(Map<String, Object> state, String fieldName) {
        Object rawValue = state.get(fieldName);
        if (rawValue instanceof Boolean booleanValue) {
            return booleanValue;
        }
        throw new IllegalStateException("会话状态日志字段非法: " + fieldName);
    }

    private String parseNullableString(Map<String, Object> state, String fieldName) {
        Object rawValue = state.get(fieldName);
        if (rawValue == null) {
            return null;
        }
        if (rawValue instanceof String stringValue) {
            return stringValue;
        }
        throw new IllegalStateException("会话状态日志字段非法: " + fieldName);
    }

    private Long parseNullableLong(Map<String, Object> state, String fieldName) {
        Object rawValue = state.get(fieldName);
        if (rawValue == null) {
            return null;
        }
        if (rawValue instanceof Number numberValue) {
            return numberValue.longValue();
        }
        throw new IllegalStateException("会话状态日志字段非法: " + fieldName);
    }

    private InboxQueueType resolveQueueTypeFromServiceMode(InboxServiceMode serviceMode) {
        return serviceMode == InboxServiceMode.MANUAL ? InboxQueueType.MANUAL_QUEUE : InboxQueueType.AI_QUEUE;
    }

    private InboxConversation applyStateChange(
        String conversationKey,
        String operatorId,
        String reason,
        InboxConversationActionType actionType,
        StateMutation mutation
    ) {
        InboxConversation conversation = requireConversation(conversationKey);
        ensureNotRebuilding(conversation);
        InboxConversation sidebarBeforeConversation = copyConversationForSidebar(conversation);

        Map<String, Object> before = snapshot(conversation);
        mutation.apply(conversation);
        Map<String, Object> after = snapshot(conversation);

        if (before.equals(after)) {
            return conversation;
        }

        long expectedProjectionUpdatedAt = requireProjectionVersion(conversation);
        long nextProjectionUpdatedAt = nextProjectionVersion(expectedProjectionUpdatedAt);
        long affectedRows = inboxConversationRepository.updateStateIfProjectionUpdatedAt(
            conversation.getId(),
            tenantContextAccessor.getRequiredTenantId(),
            conversation.getServiceMode(),
            conversation.getQueueType(),
            conversation.getPinned(),
            conversation.getAssignedAgentId(),
            conversation.getManualTakeoverUntil(),
            expectedProjectionUpdatedAt,
            nextProjectionUpdatedAt,
            LocalDateTime.now()
        );

        if (affectedRows == 0) {
            entityManager.clear();
            InboxConversation latest = requireConversation(conversationKey);
            ensureNotRebuilding(latest);
            if (after.equals(snapshot(latest))) {
                return latest;
            }
            throw new InboxConversationConflictException("会话状态冲突，请刷新后重试");
        }

        entityManager.clear();
        InboxConversation updated = requireConversation(conversationKey);
        appendLog(updated, actionType, before, snapshot(updated), operatorId, reason);
        inboxMessagesWebSocketEventPublisher.publishConversationUpdated(updated);
        if (hasSidebarConversationStateChange(sidebarBeforeConversation, updated)) {
            inboxSidebarRealtimeServiceProvider.get().onConversationStateChanged(sidebarBeforeConversation, updated);
        }
        return updated;
    }

    private boolean hasSidebarConversationStateChange(InboxConversation beforeConversation, InboxConversation afterConversation) {
        if (beforeConversation == null || afterConversation == null) {
            return false;
        }
        return beforeConversation.getServiceMode() != afterConversation.getServiceMode()
            || !Objects.equals(beforeConversation.getManualTakeoverUntil(), afterConversation.getManualTakeoverUntil())
            || !Objects.equals(beforeConversation.getAssignedAgentId(), afterConversation.getAssignedAgentId());
    }

    private InboxConversation copyConversationForSidebar(InboxConversation source) {
        InboxConversation copy = new InboxConversation();
        copy.setConversationKey(source.getConversationKey());
        copy.setCustomerKey(source.getCustomerKey());
        copy.setServiceMode(source.getServiceMode());
        copy.setAssignedAgentId(source.getAssignedAgentId());
        copy.setManualTakeoverUntil(source.getManualTakeoverUntil());
        return copy;
    }

    private void ensureNotRebuilding(InboxConversation conversation) {
        if (conversation.getProjectionUpdatedAt() != null && conversation.getProjectionUpdatedAt() == -1L) {
            throw new InboxConversationRebuildInProgressException("会话状态恢复中，请稍后重试");
        }
    }

    private void ensureRebuildInProgress(InboxConversation conversation) {
        if (!Long.valueOf(-1L).equals(conversation.getProjectionUpdatedAt())) {
            throw new InboxConversationConflictException("会话状态冲突，请刷新后重试");
        }
    }

    private long requireProjectionVersion(InboxConversation conversation) {
        if (conversation.getProjectionUpdatedAt() == null) {
            throw new InboxConversationConflictException("会话状态冲突，请刷新后重试");
        }
        return conversation.getProjectionUpdatedAt();
    }

    private long nextProjectionVersion(long expectedProjectionUpdatedAt) {
        long now = System.currentTimeMillis();
        return Math.max(now, expectedProjectionUpdatedAt + 1);
    }

    private void appendLog(
        InboxConversation conversation,
        InboxConversationActionType actionType,
        Map<String, Object> before,
        Map<String, Object> after,
        String operatorId,
        String reason
    ) {
        InboxConversationStateLog log = new InboxConversationStateLog();
        log.setConversationKey(conversation.getConversationKey());
        log.setActionType(actionType);
        log.setBeforeStateJson(toJson(before));
        log.setAfterStateJson(toJson(after));
        log.setOperatorId(operatorId);
        log.setReason(normalize(reason));
        inboxConversationStateLogRepository.save(log);
    }

    private Map<String, Object> snapshot(InboxConversation conversation) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("serviceMode", conversation.getServiceMode());
        data.put("queueType", conversation.getQueueType());
        data.put("pinned", conversation.getPinned());
        data.put("assignedAgentId", conversation.getAssignedAgentId());
        data.put("manualTakeoverUntil", conversation.getManualTakeoverUntil());
        data.put("unreadCount", conversation.getUnreadCount());
        return data;
    }

    private String toJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("状态日志序列化失败", e);
        }
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String toKeywordPattern(String keyword) {
        String normalized = normalize(keyword);
        if (normalized == null) {
            return null;
        }
        return "%" + normalized.toLowerCase(Locale.ROOT) + "%";
    }

    @FunctionalInterface
    private interface StateMutation {
        void apply(InboxConversation conversation);
    }

    public static final class InboxConversationConflictException extends RuntimeException {
        public InboxConversationConflictException(String message) {
            super(message);
        }
    }
}
