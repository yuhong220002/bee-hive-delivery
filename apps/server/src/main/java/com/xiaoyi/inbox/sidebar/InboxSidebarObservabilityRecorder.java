package com.xiaoyi.inbox.sidebar;

public interface InboxSidebarObservabilityRecorder {
    InboxSidebarObservabilityRecorder NOOP = new InboxSidebarObservabilityRecorder() {
        @Override
        public void recordRequest(InboxSidebarRefreshSection section) {
        }

        @Override
        public void recordCacheHit(String tenantId, String conversationKey, InboxSidebarRefreshSection section, String revisionKey) {
        }

        @Override
        public void recordSkipped(String tenantId, String conversationKey, InboxSidebarRefreshSection section, String revisionKey, String skipReason) {
        }

        @Override
        public void recordFailure(
            String tenantId,
            String conversationKey,
            InboxSidebarRefreshSection section,
            String route,
            String revisionKey,
            long durationMs
        ) {
        }

        @Override
        public void recordCompletion(
            String tenantId,
            String conversationKey,
            InboxSidebarRefreshSection section,
            String route,
            String revisionKey,
            long durationMs
        ) {
        }

        @Override
        public void auditManualRefresh(
            String tenantId,
            String operatorId,
            String conversationKey,
            InboxSidebarRefreshSection section,
            String basedOnRevisionKey,
            long createdAt
        ) {
        }
    };

    void recordRequest(InboxSidebarRefreshSection section);

    void recordCacheHit(String tenantId, String conversationKey, InboxSidebarRefreshSection section, String revisionKey);

    void recordSkipped(String tenantId, String conversationKey, InboxSidebarRefreshSection section, String revisionKey, String skipReason);

    void recordFailure(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String route,
        String revisionKey,
        long durationMs
    );

    void recordCompletion(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String route,
        String revisionKey,
        long durationMs
    );

    void auditManualRefresh(
        String tenantId,
        String operatorId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String basedOnRevisionKey,
        long createdAt
    );
}
