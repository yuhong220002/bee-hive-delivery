package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Optional;

@Repository
@TenantFiltering
interface InboxSidebarSnapshotRepository extends CrudRepository<InboxSidebarSnapshot, String> {
    InboxSidebarSnapshot save(InboxSidebarSnapshot entity);

    InboxSidebarSnapshot update(InboxSidebarSnapshot entity);

    Optional<InboxSidebarSnapshot> findByConversationKeyAndTenantId(String conversationKey, String tenantId);

    @Query(nativeQuery = true, value = """
        UPDATE xy_inbox_sidebar_snapshot
        SET insight_refresh_owner = :ownerToken,
            insight_refresh_lease_until = :leaseUntil
        WHERE tenant_id = :tenantId
          AND conversation_key = :conversationKey
          AND insight_revision_key = :revisionKey
          AND (
            insight_refresh_owner = :ownerToken
            OR insight_refresh_lease_until IS NULL
            OR insight_refresh_lease_until < :now
          )
        """)
    long claimInsightRefreshLease(String tenantId, String conversationKey, String revisionKey, String ownerToken, Long leaseUntil, Long now);

    @Query(nativeQuery = true, value = """
        UPDATE xy_inbox_sidebar_snapshot
        SET suggestion_refresh_owner = :ownerToken,
            suggestion_refresh_lease_until = :leaseUntil
        WHERE tenant_id = :tenantId
          AND conversation_key = :conversationKey
          AND suggestion_revision_key = :revisionKey
          AND (
            suggestion_refresh_owner = :ownerToken
            OR suggestion_refresh_lease_until IS NULL
            OR suggestion_refresh_lease_until < :now
          )
        """)
    long claimSuggestionRefreshLease(String tenantId, String conversationKey, String revisionKey, String ownerToken, Long leaseUntil, Long now);

    @Query(nativeQuery = true, value = """
        UPDATE xy_inbox_sidebar_snapshot
        SET insight_refresh_owner = NULL,
            insight_refresh_lease_until = NULL
        WHERE tenant_id = :tenantId
          AND conversation_key = :conversationKey
          AND insight_revision_key = :revisionKey
          AND insight_refresh_owner = :ownerToken
        """)
    long releaseInsightRefreshLease(String tenantId, String conversationKey, String revisionKey, String ownerToken);

    @Query(nativeQuery = true, value = """
        UPDATE xy_inbox_sidebar_snapshot
        SET suggestion_refresh_owner = NULL,
            suggestion_refresh_lease_until = NULL
        WHERE tenant_id = :tenantId
          AND conversation_key = :conversationKey
          AND suggestion_revision_key = :revisionKey
          AND suggestion_refresh_owner = :ownerToken
        """)
    long releaseSuggestionRefreshLease(String tenantId, String conversationKey, String revisionKey, String ownerToken);
}
