package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InboxSidebarRefreshCoordinatorTest {
    private InMemorySnapshotStore snapshotStore;
    private ControlledRefreshExecutor refreshExecutor;
    private InboxSidebarRefreshCoordinator coordinator;

    @BeforeEach
    void setUp() {
        snapshotStore = new InMemorySnapshotStore();
        refreshExecutor = new ControlledRefreshExecutor();
        coordinator = new InboxSidebarRefreshCoordinator(
            new SidebarRefreshEligibilityService(),
            new SidebarRevisionKeyService(),
            snapshotStore,
            refreshExecutor,
            () -> 1_750_000_000_000L
        );
    }

    @Test
    void shouldInvalidateInsightAndChainSuggestionsForEligibleInboundMessageWhenClaimed() {
        InboxConversation claimedConversation = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-7");

        InboxSidebarSnapshot snapshot = coordinator.onMeaningfulInboundMessage(
            buildInboundMessage("请问订单什么时候发货"),
            new InboxSidebarRefreshCoordinator.RefreshContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                claimedConversation,
                "insight-rev-2",
                "suggestion-rev-2"
            )
        );

        assertEquals(InboxSidebarInsightState.STALE, snapshot.getInsightStatus());
        assertEquals(InboxSidebarClaimState.CLAIMED, snapshot.getClaimState());
        assertEquals(1, refreshExecutor.requests.size());
        assertEquals(InboxSidebarRefreshSection.INSIGHT, refreshExecutor.requests.getFirst().section());
        assertTrue(coordinator.isRefreshPending("tenant-a", "conv-1", InboxSidebarRefreshSection.INSIGHT, "insight-rev-2"));

        refreshExecutor.completeFirst(InboxSidebarRefreshExecutor.RefreshOutcome.ready("{\"summary\":\"已生成 insight\"}", 1_750_000_000_123L));

        InboxSidebarSnapshot completed = snapshotStore.find("tenant-a", "conv-1");
        assertEquals(InboxSidebarInsightState.READY, completed.getInsightStatus());
        assertEquals("{\"summary\":\"已生成 insight\"}", completed.getInsightJson());
        assertEquals(2, refreshExecutor.requests.size());
        assertEquals(InboxSidebarRefreshSection.SUGGESTIONS, refreshExecutor.requests.get(1).section());
        assertTrue(coordinator.isRefreshPending("tenant-a", "conv-1", InboxSidebarRefreshSection.SUGGESTIONS, "suggestion-rev-2"));

        refreshExecutor.complete(1, InboxSidebarRefreshExecutor.RefreshOutcome.ready("[\"您好，这边帮您催一下\"]", 1_750_000_000_456L));

        InboxSidebarSnapshot finalSnapshot = snapshotStore.find("tenant-a", "conv-1");
        assertEquals(InboxSidebarSuggestedRepliesState.READY, finalSnapshot.getSuggestionStatus());
        assertEquals("[\"您好，这边帮您催一下\"]", finalSnapshot.getSuggestedRepliesJson());
        assertFalse(coordinator.isRefreshPending("tenant-a", "conv-1", InboxSidebarRefreshSection.SUGGESTIONS, "suggestion-rev-2"));
    }

    @Test
    void shouldOnlyInvalidateSuggestionsForSentMessageAndRefreshWhenClaimed() {
        InboxConversation claimedConversation = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-9");
        InboxConversation unclaimedConversation = buildConversation(InboxServiceMode.AI, null, null);

        InboxSidebarSnapshot claimedSnapshot = coordinator.onMessageSent(
            new InboxSidebarRefreshCoordinator.MessageSentContext(
                "tenant-a",
                "conv-claimed",
                "customer-1",
                claimedConversation,
                "suggestion-rev-claimed"
            )
        );
        InboxSidebarSnapshot unclaimedSnapshot = coordinator.onMessageSent(
            new InboxSidebarRefreshCoordinator.MessageSentContext(
                "tenant-a",
                "conv-unclaimed",
                "customer-2",
                unclaimedConversation,
                "suggestion-rev-unclaimed"
            )
        );

        assertEquals(InboxSidebarSuggestedRepliesState.STALE, claimedSnapshot.getSuggestionStatus());
        assertEquals(InboxSidebarSuggestedRepliesState.HIDDEN, unclaimedSnapshot.getSuggestionStatus());
        assertEquals(1, refreshExecutor.requests.size());
        assertEquals("conv-claimed", refreshExecutor.requests.getFirst().conversationKey());
    }

    @Test
    void shouldHideSuggestionsImmediatelyWhenConversationBecomesUnclaimed() {
        InboxConversation before = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-1");
        InboxConversation after = buildConversation(InboxServiceMode.AI, null, null);

        InboxSidebarSnapshot existing = new InboxSidebarSnapshot();
        existing.setTenantId("tenant-a");
        existing.setConversationKey("conv-1");
        existing.setCustomerKey("customer-1");
        existing.setClaimState(InboxSidebarClaimState.CLAIMED);
        existing.setSuggestionStatus(InboxSidebarSuggestedRepliesState.READY);
        existing.setSuggestedRepliesJson("[\"旧推荐\"]");
        snapshotStore.save(existing);

        InboxSidebarSnapshot updated = coordinator.onConversationStateChanged(
            new InboxSidebarRefreshCoordinator.ConversationStateChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                before,
                after,
                "suggestion-rev-2"
            )
        );

        assertEquals(InboxSidebarClaimState.UNCLAIMED, updated.getClaimState());
        assertEquals(InboxSidebarSuggestedRepliesState.HIDDEN, updated.getSuggestionStatus());
        assertNull(updated.getSuggestedRepliesJson());
        assertTrue(refreshExecutor.requests.isEmpty());
    }

    @Test
    void shouldRefreshSuggestionsWhenConversationBecomesClaimed() {
        InboxConversation before = buildConversation(InboxServiceMode.AI, null, null);
        InboxConversation after = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-2");

        InboxSidebarSnapshot updated = coordinator.onConversationStateChanged(
            new InboxSidebarRefreshCoordinator.ConversationStateChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                before,
                after,
                "suggestion-rev-claimed"
            )
        );

        assertEquals(InboxSidebarClaimState.CLAIMED, updated.getClaimState());
        assertEquals(InboxSidebarSuggestedRepliesState.STALE, updated.getSuggestionStatus());
        assertEquals(1, refreshExecutor.requests.size());
        assertEquals(InboxSidebarRefreshSection.SUGGESTIONS, refreshExecutor.requests.getFirst().section());
    }

    @Test
    void shouldInvalidateInsightForProfileVersionChangesWithoutWaitingForRefresh() {
        InboxConversation claimedConversation = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-7");

        InboxSidebarSnapshot snapshot = coordinator.onProfileVersionChanged(
            new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                claimedConversation,
                "insight-profile-rev-2"
            )
        );

        assertEquals(InboxSidebarInsightState.STALE, snapshot.getInsightStatus());
        assertEquals(1, refreshExecutor.requests.size());
        assertEquals(InboxSidebarRefreshSection.INSIGHT, refreshExecutor.requests.getFirst().section());
        assertSame(snapshot, coordinator.currentSnapshot("tenant-a", "conv-1"));
    }

    @Test
    void shouldIgnoreLowValueAndNonSidebarEvents() {
        ChatMessage lowValue = buildInboundMessage("OK");

        InboxSidebarSnapshot result = coordinator.onMeaningfulInboundMessage(
            lowValue,
            new InboxSidebarRefreshCoordinator.RefreshContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-7"),
                "insight-rev-1",
                "suggestion-rev-1"
            )
        );

        assertNull(result);
        assertTrue(refreshExecutor.requests.isEmpty());
        assertNull(coordinator.onIgnoredEvent("tenant-a", "conv-1"));
    }

    @Test
    void shouldReusePendingSingleFlightForSameSectionAndRevisionKey() {
        InboxConversation claimedConversation = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-7");

        coordinator.onProfileVersionChanged(
            new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                claimedConversation,
                "insight-rev-dup"
            )
        );
        coordinator.onProfileVersionChanged(
            new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                claimedConversation,
                "insight-rev-dup"
            )
        );

        assertEquals(1, refreshExecutor.requests.size());
        assertTrue(coordinator.isRefreshPending("tenant-a", "conv-1", InboxSidebarRefreshSection.INSIGHT, "insight-rev-dup"));

        refreshExecutor.completeFirst(InboxSidebarRefreshExecutor.RefreshOutcome.ready("{\"summary\":\"new\"}", 1_750_000_000_999L));

        assertFalse(coordinator.isRefreshPending("tenant-a", "conv-1", InboxSidebarRefreshSection.INSIGHT, "insight-rev-dup"));
        assertEquals(InboxSidebarInsightState.READY, snapshotStore.find("tenant-a", "conv-1").getInsightStatus());
    }

    @Test
    void shouldPreventDuplicateRefreshAcrossCoordinatorInstancesViaSnapshotLease() {
        InboxConversation claimedConversation = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-7");
        ControlledRefreshExecutor primaryExecutor = new ControlledRefreshExecutor();
        ControlledRefreshExecutor secondaryExecutor = new ControlledRefreshExecutor();
        InboxSidebarRefreshCoordinator primary = new InboxSidebarRefreshCoordinator(
            new SidebarRefreshEligibilityService(),
            new SidebarRevisionKeyService(),
            snapshotStore,
            primaryExecutor,
            () -> 1_750_000_000_000L
        );
        InboxSidebarRefreshCoordinator secondary = new InboxSidebarRefreshCoordinator(
            new SidebarRefreshEligibilityService(),
            new SidebarRevisionKeyService(),
            snapshotStore,
            secondaryExecutor,
            () -> 1_750_000_000_000L
        );

        primary.onProfileVersionChanged(
            new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                claimedConversation,
                "insight-rev-shared"
            )
        );
        secondary.onProfileVersionChanged(
            new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                claimedConversation,
                "insight-rev-shared"
            )
        );

        assertEquals(1, primaryExecutor.requests.size());
        assertTrue(secondaryExecutor.requests.isEmpty());
        assertTrue(primary.isRefreshPending("tenant-a", "conv-1", InboxSidebarRefreshSection.INSIGHT, "insight-rev-shared"));

        primaryExecutor.completeFirst(InboxSidebarRefreshExecutor.RefreshOutcome.ready("{\"summary\":\"new\"}", 1_750_000_000_999L));

        assertFalse(primary.isRefreshPending("tenant-a", "conv-1", InboxSidebarRefreshSection.INSIGHT, "insight-rev-shared"));
    }

    @Test
    void shouldIgnoreStaleRefreshCompletionForSupersededRevision() {
        InboxConversation claimedConversation = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-7");

        coordinator.onProfileVersionChanged(
            new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                claimedConversation,
                "insight-rev-old"
            )
        );
        coordinator.onProfileVersionChanged(
            new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                "tenant-a",
                "conv-1",
                "customer-1",
                claimedConversation,
                "insight-rev-new"
            )
        );

        assertEquals(2, refreshExecutor.requests.size());

        refreshExecutor.complete(0, InboxSidebarRefreshExecutor.RefreshOutcome.ready("{\"summary\":\"old\"}", 1_750_000_000_111L));
        InboxSidebarSnapshot afterOldCompletion = snapshotStore.find("tenant-a", "conv-1");
        assertEquals(InboxSidebarInsightState.STALE, afterOldCompletion.getInsightStatus());
        assertEquals("insight-rev-new", afterOldCompletion.getInsightRevisionKey());

        refreshExecutor.complete(1, InboxSidebarRefreshExecutor.RefreshOutcome.ready("{\"summary\":\"new\"}", 1_750_000_000_222L));
        InboxSidebarSnapshot finalSnapshot = snapshotStore.find("tenant-a", "conv-1");
        assertEquals(InboxSidebarInsightState.READY, finalSnapshot.getInsightStatus());
        assertEquals("{\"summary\":\"new\"}", finalSnapshot.getInsightJson());
    }

    private ChatMessage buildInboundMessage(String text) {
        ChatMessage message = new ChatMessage();
        message.setId("msg-1");
        message.setMessageType(ChatMessageType.TEXT);
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(ChatSenderRole.CUSTOMER);
        message.setRecalled(false);
        message.setTextContent(text);
        return message;
    }

    private InboxConversation buildConversation(InboxServiceMode serviceMode, Long manualTakeoverUntil, String assignedAgentId) {
        InboxConversation conversation = new InboxConversation();
        conversation.setServiceMode(serviceMode);
        conversation.setManualTakeoverUntil(manualTakeoverUntil);
        conversation.setAssignedAgentId(assignedAgentId);
        return conversation;
    }

    private static final class InMemorySnapshotStore implements InboxSidebarSnapshotStore {
        private final Map<String, InboxSidebarSnapshot> snapshots = new LinkedHashMap<>();

        @Override
        public InboxSidebarSnapshot find(String tenantId, String conversationKey) {
            return snapshots.get(key(tenantId, conversationKey));
        }

        @Override
        public InboxSidebarSnapshot save(InboxSidebarSnapshot snapshot) {
            snapshots.put(key(snapshot.getTenantId(), snapshot.getConversationKey()), snapshot);
            return snapshot;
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
            InboxSidebarSnapshot snapshot = find(tenantId, conversationKey);
            if (snapshot == null || revisionKey == null) {
                return false;
            }
            if (section == InboxSidebarRefreshSection.INSIGHT) {
                if (!revisionKey.equals(snapshot.getInsightRevisionKey())) {
                    return false;
                }
                if (snapshot.getInsightRefreshOwner() != null
                    && snapshot.getInsightRefreshLeaseUntil() != null
                    && snapshot.getInsightRefreshLeaseUntil() >= now
                    && !ownerToken.equals(snapshot.getInsightRefreshOwner())) {
                    return false;
                }
                snapshot.setInsightRefreshOwner(ownerToken);
                snapshot.setInsightRefreshLeaseUntil(leaseUntil);
                return true;
            }
            if (!revisionKey.equals(snapshot.getSuggestionRevisionKey())) {
                return false;
            }
            if (snapshot.getSuggestionRefreshOwner() != null
                && snapshot.getSuggestionRefreshLeaseUntil() != null
                && snapshot.getSuggestionRefreshLeaseUntil() >= now
                && !ownerToken.equals(snapshot.getSuggestionRefreshOwner())) {
                return false;
            }
            snapshot.setSuggestionRefreshOwner(ownerToken);
            snapshot.setSuggestionRefreshLeaseUntil(leaseUntil);
            return true;
        }

        @Override
        public void releaseRefreshLease(
            String tenantId,
            String conversationKey,
            InboxSidebarRefreshSection section,
            String revisionKey,
            String ownerToken
        ) {
            InboxSidebarSnapshot snapshot = find(tenantId, conversationKey);
            if (snapshot == null || revisionKey == null) {
                return;
            }
            if (section == InboxSidebarRefreshSection.INSIGHT
                && revisionKey.equals(snapshot.getInsightRevisionKey())
                && ownerToken.equals(snapshot.getInsightRefreshOwner())) {
                snapshot.setInsightRefreshOwner(null);
                snapshot.setInsightRefreshLeaseUntil(null);
                return;
            }
            if (section == InboxSidebarRefreshSection.SUGGESTIONS
                && revisionKey.equals(snapshot.getSuggestionRevisionKey())
                && ownerToken.equals(snapshot.getSuggestionRefreshOwner())) {
                snapshot.setSuggestionRefreshOwner(null);
                snapshot.setSuggestionRefreshLeaseUntil(null);
            }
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

        private String key(String tenantId, String conversationKey) {
            return tenantId + "::" + conversationKey;
        }
    }

    private static final class ControlledRefreshExecutor implements InboxSidebarRefreshExecutor {
        private final List<RefreshRequest> requests = new ArrayList<>();
        private final List<CompletableFuture<RefreshOutcome>> futures = new ArrayList<>();

        @Override
        public CompletionStage<RefreshOutcome> refresh(RefreshRequest request) {
            requests.add(request);
            CompletableFuture<RefreshOutcome> future = new CompletableFuture<>();
            futures.add(future);
            return future;
        }

        void completeFirst(RefreshOutcome outcome) {
            complete(0, outcome);
        }

        void complete(int index, RefreshOutcome outcome) {
            futures.get(index).complete(outcome);
        }
    }
}
