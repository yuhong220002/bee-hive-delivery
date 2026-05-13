package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.aimodel.dto.AiUsageMetadata;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public interface InboxSidebarRefreshExecutor {
    CompletionStage<RefreshOutcome> refresh(RefreshRequest request);

    record RefreshRequest(
        String tenantId,
        String conversationKey,
        String customerKey,
        InboxSidebarRefreshSection section,
        String revisionKey
    ) {
    }

    record RefreshOutcome(
        Status status,
        String payloadJson,
        String failureReason,
        String skipReason,
        Long generatedAt,
        String route,
        AiUsageMetadata usage
    ) {
        public static RefreshOutcome ready(String payloadJson, Long generatedAt) {
            return new RefreshOutcome(Status.READY, payloadJson, null, null, generatedAt, null, null);
        }

        public static RefreshOutcome ready(String payloadJson, Long generatedAt, String route, AiUsageMetadata usage) {
            return new RefreshOutcome(Status.READY, payloadJson, null, null, generatedAt, route, usage);
        }

        public static RefreshOutcome failed(String failureReason) {
            return new RefreshOutcome(Status.FAILED, null, failureReason, null, null, null, null);
        }

        public static RefreshOutcome failed(String failureReason, String route, AiUsageMetadata usage) {
            return new RefreshOutcome(Status.FAILED, null, failureReason, null, null, route, usage);
        }

        public static RefreshOutcome skipped(String skipReason) {
            return new RefreshOutcome(Status.SKIPPED, null, null, skipReason, null, null, null);
        }

        public static RefreshOutcome skipped(String skipReason, String route, AiUsageMetadata usage) {
            return new RefreshOutcome(Status.SKIPPED, null, null, skipReason, null, route, usage);
        }
    }

    enum Status {
        READY,
        FAILED,
        SKIPPED
    }

    final class Noop implements InboxSidebarRefreshExecutor {
        @Override
        public CompletionStage<RefreshOutcome> refresh(RefreshRequest request) {
            return CompletableFuture.completedFuture(RefreshOutcome.skipped("noop_executor"));
        }
    }
}
