package com.xiaoyi.inbox.sidebar;

import jakarta.inject.Singleton;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

@Singleton
class NoopInboxSidebarRefreshExecutor implements InboxSidebarRefreshExecutor {
    @Override
    public CompletionStage<RefreshOutcome> refresh(RefreshRequest request) {
        return CompletableFuture.completedFuture(RefreshOutcome.skipped("noop_executor"));
    }
}
