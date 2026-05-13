package com.xiaoyi.inbox.sidebar;

import jakarta.validation.ConstraintViolationException;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

@Singleton
@RequiredArgsConstructor
class RepositoryBackedInboxSidebarSnapshotStore implements InboxSidebarSnapshotStore {
    private static final String SNAPSHOT_UNIQUE_CONSTRAINT = "uniq_inbox_sidebar_snapshot_tenant_conversation";

    private final InboxSidebarSnapshotRepository snapshotRepository;

    @Override
    public InboxSidebarSnapshot find(String tenantId, String conversationKey) {
        return snapshotRepository.findByConversationKeyAndTenantId(conversationKey, tenantId).orElse(null);
    }

    @Override
    public InboxSidebarSnapshot save(InboxSidebarSnapshot snapshot) {
        if (snapshot.getId() != null) {
            return snapshotRepository.update(snapshot);
        }

        try {
            return snapshotRepository.save(snapshot);
        } catch (RuntimeException error) {
            if (!isDuplicateSnapshot(error)) {
                throw error;
            }
            return snapshotRepository.findByConversationKeyAndTenantId(snapshot.getConversationKey(), snapshot.getTenantId())
                .orElseThrow(() -> new IllegalStateException("侧边栏快照首建冲突后无法重新读取", error));
        }
    }

    private boolean isDuplicateSnapshot(Throwable error) {
        Throwable current = error;
        while (current != null) {
            String className = current.getClass().getName();
            String message = current.getMessage();
            String normalizedMessage = message == null ? "" : message.toLowerCase(Locale.ROOT);
            boolean constraintNamed = normalizedMessage.contains(SNAPSHOT_UNIQUE_CONSTRAINT);
            boolean constraintType = current instanceof ConstraintViolationException
                || className.endsWith("ConstraintViolationException")
                || className.endsWith("SQLIntegrityConstraintViolationException");
            if (constraintNamed && constraintType) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    @Override
    public boolean tryAcquireRefreshLease(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String revisionKey,
        String ownerToken,
        long leaseUntil,
        long now
    ) {
        if (section == InboxSidebarRefreshSection.INSIGHT) {
            return snapshotRepository.claimInsightRefreshLease(tenantId, conversationKey, revisionKey, ownerToken, leaseUntil, now) > 0;
        }
        return snapshotRepository.claimSuggestionRefreshLease(tenantId, conversationKey, revisionKey, ownerToken, leaseUntil, now) > 0;
    }

    @Override
    public void releaseRefreshLease(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String revisionKey,
        String ownerToken
    ) {
        if (section == InboxSidebarRefreshSection.INSIGHT) {
            snapshotRepository.releaseInsightRefreshLease(tenantId, conversationKey, revisionKey, ownerToken);
            return;
        }
        snapshotRepository.releaseSuggestionRefreshLease(tenantId, conversationKey, revisionKey, ownerToken);
    }

    @Override
    public boolean hasActiveRefreshLease(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String revisionKey,
        long now
    ) {
        InboxSidebarSnapshot snapshot = find(tenantId, conversationKey);
        if (snapshot == null || revisionKey == null) {
            return false;
        }
        if (section == InboxSidebarRefreshSection.INSIGHT) {
            return revisionKey.equals(snapshot.getInsightRevisionKey())
                && snapshot.getInsightRefreshOwner() != null
                && snapshot.getInsightRefreshLeaseUntil() != null
                && snapshot.getInsightRefreshLeaseUntil() >= now;
        }
        return revisionKey.equals(snapshot.getSuggestionRevisionKey())
            && snapshot.getSuggestionRefreshOwner() != null
            && snapshot.getSuggestionRefreshLeaseUntil() != null
            && snapshot.getSuggestionRefreshLeaseUntil() >= now;
    }
}
