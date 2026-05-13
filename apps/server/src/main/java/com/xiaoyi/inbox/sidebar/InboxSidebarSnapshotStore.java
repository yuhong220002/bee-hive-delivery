package com.xiaoyi.inbox.sidebar;

public interface InboxSidebarSnapshotStore {
    InboxSidebarSnapshot find(String tenantId, String conversationKey);

    InboxSidebarSnapshot save(InboxSidebarSnapshot snapshot);

    boolean tryAcquireRefreshLease(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String revisionKey,
        String ownerToken,
        long leaseUntil,
        long now
    );

    void releaseRefreshLease(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String revisionKey,
        String ownerToken
    );

    boolean hasActiveRefreshLease(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String revisionKey,
        long now
    );
}
