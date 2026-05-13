package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.websocket.InboxMessagesWebSocketEventPublisher;
import jakarta.inject.Singleton;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.function.LongSupplier;

@Singleton
public class InboxSidebarRefreshCoordinator {
    private static final long REFRESH_LEASE_MS = 30_000L;

    private final SidebarRefreshEligibilityService eligibilityService;
    private final SidebarRevisionKeyService revisionKeyService;
    private final InboxSidebarSnapshotStore snapshotStore;
    private final InboxSidebarRefreshExecutor refreshExecutor;
    private final InboxMessagesWebSocketEventPublisher eventPublisher;
    private final InboxSidebarObservabilityRecorder observabilityRecorder;
    private final LongSupplier nowSupplier;

    public InboxSidebarRefreshCoordinator(
        SidebarRefreshEligibilityService eligibilityService,
        SidebarRevisionKeyService revisionKeyService,
        InboxSidebarSnapshotStore snapshotStore,
        InboxSidebarRefreshExecutor refreshExecutor,
        InboxMessagesWebSocketEventPublisher eventPublisher
    ) {
        this(
            eligibilityService,
            revisionKeyService,
            snapshotStore,
            refreshExecutor,
            eventPublisher,
            InboxSidebarObservabilityRecorder.NOOP,
            System::currentTimeMillis
        );
    }

    public InboxSidebarRefreshCoordinator(
        SidebarRefreshEligibilityService eligibilityService,
        SidebarRevisionKeyService revisionKeyService,
        InboxSidebarSnapshotStore snapshotStore,
        InboxSidebarRefreshExecutor refreshExecutor
    ) {
        this(
            eligibilityService,
            revisionKeyService,
            snapshotStore,
            refreshExecutor,
            null,
            InboxSidebarObservabilityRecorder.NOOP,
            System::currentTimeMillis
        );
    }

    InboxSidebarRefreshCoordinator(
        SidebarRefreshEligibilityService eligibilityService,
        SidebarRevisionKeyService revisionKeyService,
        InboxSidebarSnapshotStore snapshotStore,
        InboxSidebarRefreshExecutor refreshExecutor,
        LongSupplier nowSupplier
    ) {
        this(
            eligibilityService,
            revisionKeyService,
            snapshotStore,
            refreshExecutor,
            null,
            InboxSidebarObservabilityRecorder.NOOP,
            nowSupplier
        );
    }

    InboxSidebarRefreshCoordinator(
        SidebarRefreshEligibilityService eligibilityService,
        SidebarRevisionKeyService revisionKeyService,
        InboxSidebarSnapshotStore snapshotStore,
        InboxSidebarRefreshExecutor refreshExecutor,
        InboxSidebarObservabilityRecorder observabilityRecorder,
        LongSupplier nowSupplier
    ) {
        this(eligibilityService, revisionKeyService, snapshotStore, refreshExecutor, null, observabilityRecorder, nowSupplier);
    }

    InboxSidebarRefreshCoordinator(
        SidebarRefreshEligibilityService eligibilityService,
        SidebarRevisionKeyService revisionKeyService,
        InboxSidebarSnapshotStore snapshotStore,
        InboxSidebarRefreshExecutor refreshExecutor,
        InboxMessagesWebSocketEventPublisher eventPublisher,
        InboxSidebarObservabilityRecorder observabilityRecorder,
        LongSupplier nowSupplier
    ) {
        this.eligibilityService = Objects.requireNonNull(eligibilityService, "eligibilityService must not be null");
        this.revisionKeyService = Objects.requireNonNull(revisionKeyService, "revisionKeyService must not be null");
        this.snapshotStore = Objects.requireNonNull(snapshotStore, "snapshotStore must not be null");
        this.refreshExecutor = Objects.requireNonNull(refreshExecutor, "refreshExecutor must not be null");
        this.eventPublisher = eventPublisher;
        this.observabilityRecorder = observabilityRecorder == null ? InboxSidebarObservabilityRecorder.NOOP : observabilityRecorder;
        this.nowSupplier = Objects.requireNonNull(nowSupplier, "nowSupplier must not be null");
    }

    public InboxSidebarSnapshot ensureSnapshotForRead(RefreshContext context) {
        InboxSidebarSnapshot existing = currentSnapshot(context.tenantId(), context.conversationKey());
        if (existing != null) {
            return existing;
        }

        InboxSidebarClaimState claimState = resolveClaimState(context.conversation());
        InboxSidebarSnapshot snapshot = upsertSnapshot(context, claimState);
        updateInsightRevision(snapshot, context.insightRevisionKey());
        snapshot.setInsightStatus(InboxSidebarInsightState.PENDING);
        snapshot.setLastTriggeredAt(now());
        snapshot.setFailureReason(null);
        if (claimState == InboxSidebarClaimState.CLAIMED && hasText(context.suggestionRevisionKey())) {
            updateSuggestionRevision(snapshot, context.suggestionRevisionKey());
            snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.PENDING);
        } else {
            hideSuggestions(snapshot, context.suggestionRevisionKey());
        }
        snapshot = snapshotStore.save(snapshot);
        publishInvalidated(snapshot);
        enqueue(
            buildRequest(context, InboxSidebarRefreshSection.INSIGHT, context.insightRevisionKey()),
            completedSnapshot -> {
                if (claimState == InboxSidebarClaimState.CLAIMED && hasText(context.suggestionRevisionKey())) {
                    updateSuggestionRevision(completedSnapshot, context.suggestionRevisionKey());
                    completedSnapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.PENDING);
                    completedSnapshot.setLastTriggeredAt(now());
                    completedSnapshot.setFailureReason(null);
                    InboxSidebarSnapshot saved = snapshotStore.save(completedSnapshot);
                    publishInvalidated(saved);
                    enqueue(buildRequest(context, InboxSidebarRefreshSection.SUGGESTIONS, context.suggestionRevisionKey()), null);
                }
            }
        );
        return snapshot;
    }

    public InboxSidebarSnapshot refreshInsightManually(RefreshContext context) {
        InboxSidebarClaimState claimState = resolveClaimState(context.conversation());
        InboxSidebarSnapshot snapshot = upsertSnapshot(context, claimState);
        updateInsightRevision(snapshot, context.insightRevisionKey());
        snapshot.setInsightStatus(hasText(snapshot.getInsightJson()) ? InboxSidebarInsightState.STALE : InboxSidebarInsightState.PENDING);
        snapshot.setLastTriggeredAt(now());
        snapshot.setFailureReason(null);
        snapshot = snapshotStore.save(snapshot);
        publishInvalidated(snapshot);
        enqueue(buildRequest(context, InboxSidebarRefreshSection.INSIGHT, context.insightRevisionKey()), null);
        return snapshot;
    }

    public InboxSidebarSnapshot refreshSuggestionsManually(RefreshContext context) {
        InboxSidebarClaimState claimState = resolveClaimState(context.conversation());
        InboxSidebarSnapshot snapshot = upsertSnapshot(context, claimState);
        updateSuggestionRevision(snapshot, context.suggestionRevisionKey());
        snapshot.setLastTriggeredAt(now());
        snapshot.setFailureReason(null);
        if (claimState != InboxSidebarClaimState.CLAIMED) {
            hideSuggestions(snapshot, context.suggestionRevisionKey());
            snapshot = snapshotStore.save(snapshot);
            publishInvalidated(snapshot);
            return snapshot;
        }

        snapshot.setSuggestionStatus(hasText(snapshot.getSuggestedRepliesJson()) ? InboxSidebarSuggestedRepliesState.STALE : InboxSidebarSuggestedRepliesState.PENDING);
        snapshot = snapshotStore.save(snapshot);
        publishInvalidated(snapshot);
        enqueue(buildRequest(context, InboxSidebarRefreshSection.SUGGESTIONS, context.suggestionRevisionKey()), null);
        return snapshot;
    }

    public InboxSidebarSnapshot onMeaningfulInboundMessage(ChatMessage message, RefreshContext context) {
        SidebarRefreshEligibilityService.EligibilityResult eligibility = eligibilityService.evaluate(message);
        if (!eligibility.eligible()) {
            observabilityRecorder.recordSkipped(
                context.tenantId(),
                context.conversationKey(),
                InboxSidebarRefreshSection.INSIGHT,
                context.insightRevisionKey(),
                eligibility.reason() == null ? "not_eligible" : eligibility.reason()
            );
            return currentSnapshot(context.tenantId(), context.conversationKey());
        }

        InboxSidebarClaimState claimState = resolveClaimState(context.conversation());
        InboxSidebarSnapshot snapshot = upsertSnapshot(context, claimState);
        updateInsightRevision(snapshot, context.insightRevisionKey());
        snapshot.setInsightStatus(InboxSidebarInsightState.STALE);
        snapshot.setLastTriggeredAt(now());
        snapshot.setFailureReason(null);
        snapshot = snapshotStore.save(snapshot);
        publishInvalidated(snapshot);

        enqueue(
            buildRequest(context, InboxSidebarRefreshSection.INSIGHT, context.insightRevisionKey()),
            completedSnapshot -> {
                if (claimState == InboxSidebarClaimState.CLAIMED && hasText(context.suggestionRevisionKey())) {
                    updateSuggestionRevision(completedSnapshot, context.suggestionRevisionKey());
                    completedSnapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.STALE);
                    completedSnapshot.setLastTriggeredAt(now());
                    completedSnapshot.setFailureReason(null);
                    InboxSidebarSnapshot saved = snapshotStore.save(completedSnapshot);
                    publishInvalidated(saved);
                    enqueue(buildRequest(context, InboxSidebarRefreshSection.SUGGESTIONS, context.suggestionRevisionKey()), null);
                }
            }
        );
        return snapshot;
    }

    public InboxSidebarSnapshot onMessageSent(MessageSentContext context) {
        InboxSidebarClaimState claimState = resolveClaimState(context.conversation());
        InboxSidebarSnapshot snapshot = upsertSnapshot(context.toRefreshContext(), claimState);
        updateSuggestionRevision(snapshot, context.suggestionRevisionKey());
        snapshot.setLastTriggeredAt(now());
        snapshot.setFailureReason(null);
        if (claimState == InboxSidebarClaimState.CLAIMED) {
            snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.STALE);
            snapshot = snapshotStore.save(snapshot);
            publishInvalidated(snapshot);
            enqueue(buildRequest(context.toRefreshContext(), InboxSidebarRefreshSection.SUGGESTIONS, context.suggestionRevisionKey()), null);
            return snapshot;
        }

        hideSuggestions(snapshot, context.suggestionRevisionKey());
        snapshot = snapshotStore.save(snapshot);
        publishInvalidated(snapshot);
        return snapshot;
    }

    public InboxSidebarSnapshot onConversationStateChanged(ConversationStateChangeContext context) {
        InboxSidebarClaimState before = resolveClaimState(context.beforeConversation());
        InboxSidebarClaimState after = resolveClaimState(context.afterConversation());
        InboxSidebarSnapshot snapshot = upsertSnapshot(context.toRefreshContext(), after);
        updateSuggestionRevision(snapshot, context.suggestionRevisionKey());
        snapshot.setLastTriggeredAt(now());
        snapshot.setFailureReason(null);

        if (before == InboxSidebarClaimState.CLAIMED && after == InboxSidebarClaimState.UNCLAIMED) {
            hideSuggestions(snapshot, context.suggestionRevisionKey());
            snapshot = snapshotStore.save(snapshot);
            publishInvalidated(snapshot);
            return snapshot;
        }

        if (after == InboxSidebarClaimState.CLAIMED) {
            snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.STALE);
            snapshot = snapshotStore.save(snapshot);
            publishInvalidated(snapshot);
            enqueue(buildRequest(context.toRefreshContext(), InboxSidebarRefreshSection.SUGGESTIONS, context.suggestionRevisionKey()), null);
            return snapshot;
        }

        hideSuggestions(snapshot, context.suggestionRevisionKey());
        snapshot = snapshotStore.save(snapshot);
        publishInvalidated(snapshot);
        return snapshot;
    }

    public InboxSidebarSnapshot onProfileVersionChanged(ProfileVersionChangeContext context) {
        InboxSidebarClaimState claimState = resolveClaimState(context.conversation());
        InboxSidebarSnapshot snapshot = upsertSnapshot(context.toRefreshContext(), claimState);
        updateInsightRevision(snapshot, context.insightRevisionKey());
        snapshot.setInsightStatus(InboxSidebarInsightState.STALE);
        snapshot.setLastTriggeredAt(now());
        snapshot.setFailureReason(null);
        snapshot = snapshotStore.save(snapshot);
        publishInvalidated(snapshot);
        enqueue(buildRequest(context.toRefreshContext(), InboxSidebarRefreshSection.INSIGHT, context.insightRevisionKey()), null);
        return snapshot;
    }

    public InboxSidebarSnapshot onIgnoredEvent(String tenantId, String conversationKey) {
        return currentSnapshot(tenantId, conversationKey);
    }

    public boolean isRefreshPending(String tenantId, String conversationKey, InboxSidebarRefreshSection section, String revisionKey) {
        return snapshotStore.hasActiveRefreshLease(tenantId, conversationKey, section, revisionKey, now());
    }

    public InboxSidebarSnapshot currentSnapshot(String tenantId, String conversationKey) {
        return snapshotStore.find(tenantId, conversationKey);
    }

    private InboxSidebarRefreshExecutor.RefreshRequest buildRequest(
        RefreshContext context,
        InboxSidebarRefreshSection section,
        String revisionKey
    ) {
        return new InboxSidebarRefreshExecutor.RefreshRequest(
            context.tenantId(),
            context.conversationKey(),
            context.customerKey(),
            section,
            revisionKey
        );
    }

    private void enqueue(
        InboxSidebarRefreshExecutor.RefreshRequest request,
        RefreshCompletionHook completionHook
    ) {
        if (!hasText(request.revisionKey())) {
            observabilityRecorder.recordSkipped(request.tenantId(), request.conversationKey(), request.section(), request.revisionKey(), "missing_revision_key");
            return;
        }

        long startedAt = now();
        String ownerToken = UUID.randomUUID().toString();
        long leaseUntil = startedAt + REFRESH_LEASE_MS;
        boolean acquired = snapshotStore.tryAcquireRefreshLease(
            request.tenantId(),
            request.conversationKey(),
            request.section(),
            request.revisionKey(),
            ownerToken,
            leaseUntil,
            startedAt
        );
        if (!acquired) {
            return;
        }

        observabilityRecorder.recordRequest(request.section());
        CompletionStage<InboxSidebarRefreshExecutor.RefreshOutcome> stage;
        try {
            stage = refreshExecutor.refresh(request);
        } catch (Exception error) {
            snapshotStore.releaseRefreshLease(
                request.tenantId(),
                request.conversationKey(),
                request.section(),
                request.revisionKey(),
                ownerToken
            );
            applyFailure(request, error.getMessage(), null, Math.max(0L, now() - startedAt));
            return;
        }

        stage.whenComplete((outcome, error) -> {
            long durationMs = Math.max(0L, now() - startedAt);
            try {
                if (error != null) {
                    applyFailure(request, error.getMessage(), null, durationMs);
                    return;
                }
                applyOutcome(request, outcome, completionHook, durationMs);
            } finally {
                snapshotStore.releaseRefreshLease(
                    request.tenantId(),
                    request.conversationKey(),
                    request.section(),
                    request.revisionKey(),
                    ownerToken
                );
            }
        });
    }

    private void applyOutcome(
        InboxSidebarRefreshExecutor.RefreshRequest request,
        InboxSidebarRefreshExecutor.RefreshOutcome outcome,
        RefreshCompletionHook completionHook,
        long durationMs
    ) {
        if (outcome == null || isStaleRequest(request)) {
            return;
        }

        InboxSidebarSnapshot snapshot = currentSnapshot(request.tenantId(), request.conversationKey());
        if (snapshot == null) {
            return;
        }

        if (outcome.status() == InboxSidebarRefreshExecutor.Status.SKIPPED) {
            observabilityRecorder.recordSkipped(
                request.tenantId(),
                request.conversationKey(),
                request.section(),
                request.revisionKey(),
                outcome.skipReason()
            );
            if (completionHook != null) {
                completionHook.afterCompletion(snapshot);
            }
            return;
        }

        switch (request.section()) {
            case INSIGHT -> applyInsightOutcome(snapshot, request, outcome);
            case SUGGESTIONS -> applySuggestionOutcome(snapshot, request, outcome);
        }
        InboxSidebarSnapshot saved = snapshotStore.save(snapshot);
        if (outcome.status() == InboxSidebarRefreshExecutor.Status.READY) {
            observabilityRecorder.recordCompletion(
                request.tenantId(),
                request.conversationKey(),
                request.section(),
                outcome.route(),
                request.revisionKey(),
                durationMs
            );
            publishReady(saved);
        } else {
            observabilityRecorder.recordFailure(
                request.tenantId(),
                request.conversationKey(),
                request.section(),
                outcome.route(),
                request.revisionKey(),
                durationMs
            );
            publishFailed(saved);
        }
        if (completionHook != null && outcome.status() == InboxSidebarRefreshExecutor.Status.READY) {
            completionHook.afterCompletion(saved);
        }
    }

    private void applyInsightOutcome(
        InboxSidebarSnapshot snapshot,
        InboxSidebarRefreshExecutor.RefreshRequest request,
        InboxSidebarRefreshExecutor.RefreshOutcome outcome
    ) {
        if (outcome.status() == InboxSidebarRefreshExecutor.Status.READY) {
            updateInsightRevision(snapshot, request.revisionKey());
            snapshot.setInsightStatus(InboxSidebarInsightState.READY);
            snapshot.setInsightJson(outcome.payloadJson());
            snapshot.setGeneratedAt(defaultGeneratedAt(outcome.generatedAt()));
            snapshot.setFailureReason(null);
            return;
        }
        snapshot.setInsightStatus(InboxSidebarInsightState.FAILED);
        snapshot.setFailureReason(outcome.failureReason());
    }

    private void applySuggestionOutcome(
        InboxSidebarSnapshot snapshot,
        InboxSidebarRefreshExecutor.RefreshRequest request,
        InboxSidebarRefreshExecutor.RefreshOutcome outcome
    ) {
        if (outcome.status() == InboxSidebarRefreshExecutor.Status.READY) {
            updateSuggestionRevision(snapshot, request.revisionKey());
            snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.READY);
            snapshot.setSuggestedRepliesJson(outcome.payloadJson());
            snapshot.setGeneratedAt(defaultGeneratedAt(outcome.generatedAt()));
            snapshot.setFailureReason(null);
            return;
        }
        snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.FAILED);
        snapshot.setFailureReason(outcome.failureReason());
    }

    private void applyFailure(
        InboxSidebarRefreshExecutor.RefreshRequest request,
        String failureReason,
        String route,
        long durationMs
    ) {
        if (isStaleRequest(request)) {
            return;
        }
        InboxSidebarSnapshot snapshot = currentSnapshot(request.tenantId(), request.conversationKey());
        if (snapshot == null) {
            return;
        }
        if (request.section() == InboxSidebarRefreshSection.INSIGHT) {
            snapshot.setInsightStatus(InboxSidebarInsightState.FAILED);
        } else {
            snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.FAILED);
        }
        snapshot.setFailureReason(failureReason);
        InboxSidebarSnapshot saved = snapshotStore.save(snapshot);
        observabilityRecorder.recordFailure(
            request.tenantId(),
            request.conversationKey(),
            request.section(),
            route,
            request.revisionKey(),
            durationMs
        );
        publishFailed(saved);
    }

    private boolean isStaleRequest(InboxSidebarRefreshExecutor.RefreshRequest request) {
        InboxSidebarSnapshot snapshot = currentSnapshot(request.tenantId(), request.conversationKey());
        if (snapshot == null) {
            return true;
        }
        String currentRevisionKey = request.section() == InboxSidebarRefreshSection.INSIGHT
            ? snapshot.getInsightRevisionKey()
            : snapshot.getSuggestionRevisionKey();
        return !Objects.equals(currentRevisionKey, request.revisionKey());
    }

    private InboxSidebarSnapshot upsertSnapshot(RefreshContext context, InboxSidebarClaimState claimState) {
        InboxSidebarSnapshot snapshot = currentSnapshot(context.tenantId(), context.conversationKey());
        if (snapshot == null) {
            snapshot = new InboxSidebarSnapshot();
            snapshot.setTenantId(context.tenantId());
            snapshot.setConversationKey(context.conversationKey());
        }
        snapshot.setTenantId(context.tenantId());
        snapshot.setConversationKey(context.conversationKey());
        snapshot.setCustomerKey(context.customerKey());
        snapshot.setClaimState(claimState);
        return snapshot;
    }

    private void updateInsightRevision(InboxSidebarSnapshot snapshot, String revisionKey) {
        if (!Objects.equals(snapshot.getInsightRevisionKey(), revisionKey)) {
            clearInsightRefreshLease(snapshot);
        }
        snapshot.setInsightRevisionKey(revisionKey);
    }

    private void updateSuggestionRevision(InboxSidebarSnapshot snapshot, String revisionKey) {
        if (!Objects.equals(snapshot.getSuggestionRevisionKey(), revisionKey)) {
            clearSuggestionRefreshLease(snapshot);
        }
        snapshot.setSuggestionRevisionKey(revisionKey);
    }

    private void clearInsightRefreshLease(InboxSidebarSnapshot snapshot) {
        snapshot.setInsightRefreshOwner(null);
        snapshot.setInsightRefreshLeaseUntil(null);
    }

    private void clearSuggestionRefreshLease(InboxSidebarSnapshot snapshot) {
        snapshot.setSuggestionRefreshOwner(null);
        snapshot.setSuggestionRefreshLeaseUntil(null);
    }

    private void hideSuggestions(InboxSidebarSnapshot snapshot, String revisionKey) {
        updateSuggestionRevision(snapshot, revisionKey);
        snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.HIDDEN);
        snapshot.setSuggestedRepliesJson(null);
    }

    private InboxSidebarClaimState resolveClaimState(InboxConversation conversation) {
        return revisionKeyService.resolveClaimState(conversation, now());
    }

    private long defaultGeneratedAt(Long generatedAt) {
        return generatedAt == null ? now() : generatedAt;
    }

    private long now() {
        return nowSupplier.getAsLong();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private void publishInvalidated(InboxSidebarSnapshot snapshot) {
        if (eventPublisher != null && snapshot != null) {
            eventPublisher.publishSidebarInvalidated(snapshot.getTenantId(), snapshot);
        }
    }

    private void publishReady(InboxSidebarSnapshot snapshot) {
        if (eventPublisher != null && snapshot != null) {
            eventPublisher.publishSidebarReady(snapshot.getTenantId(), snapshot);
        }
    }

    private void publishFailed(InboxSidebarSnapshot snapshot) {
        if (eventPublisher != null && snapshot != null) {
            eventPublisher.publishSidebarFailed(snapshot.getTenantId(), snapshot);
        }
    }

    @FunctionalInterface
    private interface RefreshCompletionHook {
        void afterCompletion(InboxSidebarSnapshot snapshot);
    }

    public record RefreshContext(
        String tenantId,
        String conversationKey,
        String customerKey,
        InboxConversation conversation,
        String insightRevisionKey,
        String suggestionRevisionKey
    ) {
    }

    public record MessageSentContext(
        String tenantId,
        String conversationKey,
        String customerKey,
        InboxConversation conversation,
        String suggestionRevisionKey
    ) {
        RefreshContext toRefreshContext() {
            return new RefreshContext(tenantId, conversationKey, customerKey, conversation, null, suggestionRevisionKey);
        }
    }

    public record ConversationStateChangeContext(
        String tenantId,
        String conversationKey,
        String customerKey,
        InboxConversation beforeConversation,
        InboxConversation afterConversation,
        String suggestionRevisionKey
    ) {
        RefreshContext toRefreshContext() {
            return new RefreshContext(tenantId, conversationKey, customerKey, afterConversation, null, suggestionRevisionKey);
        }
    }

    public record ProfileVersionChangeContext(
        String tenantId,
        String conversationKey,
        String customerKey,
        InboxConversation conversation,
        String insightRevisionKey
    ) {
        RefreshContext toRefreshContext() {
            return new RefreshContext(tenantId, conversationKey, customerKey, conversation, insightRevisionKey, null);
        }
    }
}
