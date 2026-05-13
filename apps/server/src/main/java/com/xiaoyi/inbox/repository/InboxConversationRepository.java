package com.xiaoyi.inbox.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.repository.PageableRepository;
import jakarta.annotation.Nullable;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
@TenantFiltering
public interface InboxConversationRepository extends PageableRepository<InboxConversation, String> {
    InboxConversation save(InboxConversation entity);

    InboxConversation update(InboxConversation entity);

    Optional<InboxConversation> findByConversationKeyAndTenantId(String conversationKey, String tenantId);

    @Query(
        value = """
            SELECT ic FROM xy_inbox_conversation ic
            WHERE ic.tenantId = :tenantId
              AND (:queueType IS NULL OR ic.queueType = :queueType)
              AND (:serviceMode IS NULL OR ic.serviceMode = :serviceMode)
              AND (:intentFlagged IS NULL OR :intentFlagged = FALSE OR (ic.intentFlagsJson IS NOT NULL AND TRIM(ic.intentFlagsJson) <> '' AND TRIM(ic.intentFlagsJson) <> '[]'))
              AND (:riskFlagged IS NULL OR :riskFlagged = FALSE OR (ic.riskFlagsJson IS NOT NULL AND TRIM(ic.riskFlagsJson) <> '' AND TRIM(ic.riskFlagsJson) <> '[]'))
              AND (:keywordPattern IS NULL OR LOWER(ic.title) LIKE :keywordPattern)
            ORDER BY ic.pinned DESC, ic.lastMessageAt DESC, ic.updatedTime DESC
            """,
        countQuery = """
            SELECT COUNT(ic) FROM xy_inbox_conversation ic
            WHERE ic.tenantId = :tenantId
              AND (:queueType IS NULL OR ic.queueType = :queueType)
              AND (:serviceMode IS NULL OR ic.serviceMode = :serviceMode)
              AND (:intentFlagged IS NULL OR :intentFlagged = FALSE OR (ic.intentFlagsJson IS NOT NULL AND TRIM(ic.intentFlagsJson) <> '' AND TRIM(ic.intentFlagsJson) <> '[]'))
              AND (:riskFlagged IS NULL OR :riskFlagged = FALSE OR (ic.riskFlagsJson IS NOT NULL AND TRIM(ic.riskFlagsJson) <> '' AND TRIM(ic.riskFlagsJson) <> '[]'))
              AND (:keywordPattern IS NULL OR LOWER(ic.title) LIKE :keywordPattern)
            """
    )
    Page<InboxConversation> search(
        String tenantId,
        @Nullable
        InboxQueueType queueType,
        @Nullable
        InboxServiceMode serviceMode,
        @Nullable
        Boolean intentFlagged,
        @Nullable
        Boolean riskFlagged,
        @Nullable
        String keywordPattern,
        Pageable pageable
    );

    @Query("""
        UPDATE xy_inbox_conversation
        SET serviceMode = :serviceMode,
            queueType = :queueType,
            pinned = :pinned,
            assignedAgentId = :assignedAgentId,
            manualTakeoverUntil = :manualTakeoverUntil,
            projectionUpdatedAt = :nextProjectionUpdatedAt,
            updatedTime = :updatedTime
        WHERE id = :id
          AND tenantId = :tenantId
          AND projectionUpdatedAt = :expectedProjectionUpdatedAt
        """)
    long updateStateIfProjectionUpdatedAt(
        String id,
        String tenantId,
        InboxServiceMode serviceMode,
        InboxQueueType queueType,
        Boolean pinned,
        @Nullable
        String assignedAgentId,
        @Nullable
        Long manualTakeoverUntil,
        Long expectedProjectionUpdatedAt,
        Long nextProjectionUpdatedAt,
        LocalDateTime updatedTime
    );

    @Query("""
        UPDATE xy_inbox_conversation
        SET unreadCount = :newUnreadCount,
            updatedTime = :updatedTime
        WHERE id = :id
          AND tenantId = :tenantId
          AND projectionUpdatedAt = :expectedProjectionUpdatedAt
          AND unreadCount = :expectedUnreadCount
        """)
    long updateUnreadCountIfUnchanged(
        String id,
        String tenantId,
        Integer expectedUnreadCount,
        Integer newUnreadCount,
        Long expectedProjectionUpdatedAt,
        LocalDateTime updatedTime
    );

    @Query("""
        UPDATE xy_inbox_conversation
        SET projectionUpdatedAt = :nextProjectionUpdatedAt,
            updatedTime = :updatedTime
        WHERE id = :id
          AND tenantId = :tenantId
          AND projectionUpdatedAt = :expectedProjectionUpdatedAt
        """)
    long updateProjectionUpdatedAtIfUnchanged(
        String id,
        String tenantId,
        Long expectedProjectionUpdatedAt,
        Long nextProjectionUpdatedAt,
        LocalDateTime updatedTime
    );

    @Query("""
        UPDATE xy_inbox_conversation
        SET projectionUpdatedAt = :restoredProjectionUpdatedAt,
            updatedTime = :restoredUpdatedTime
        WHERE id = :id
          AND tenantId = :tenantId
          AND projectionUpdatedAt = :expectedLockedProjectionUpdatedAt
        """)
    long restoreProjectionUpdatedAtIfLocked(
        String id,
        String tenantId,
        Long expectedLockedProjectionUpdatedAt,
        Long restoredProjectionUpdatedAt,
        LocalDateTime restoredUpdatedTime
    );
}
