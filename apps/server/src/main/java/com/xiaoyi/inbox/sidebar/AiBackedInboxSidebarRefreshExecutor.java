package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import io.micronaut.context.annotation.Replaces;
import io.micronaut.scheduling.TaskExecutors;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.Optional;

@Singleton
@Replaces(NoopInboxSidebarRefreshExecutor.class)
class AiBackedInboxSidebarRefreshExecutor implements InboxSidebarRefreshExecutor {
    private final InboxSidebarInsightGenerationService insightGenerationService;
    private final SidebarSuggestionGenerationService suggestionGenerationService;
    private final InboxConversationService inboxConversationService;
    private final InboxSidebarSnapshotStore snapshotStore;
    private final JuziWecomAccountBindingRepository juziWecomAccountBindingRepository;
    private final JuziAgentBindingService juziAgentBindingService;
    private final TenantContextAccessor tenantContextAccessor;
    private final ExecutorService blockingExecutor;

    AiBackedInboxSidebarRefreshExecutor(
        InboxSidebarInsightGenerationService insightGenerationService,
        SidebarSuggestionGenerationService suggestionGenerationService,
        InboxConversationService inboxConversationService,
        InboxSidebarSnapshotStore snapshotStore,
        JuziWecomAccountBindingRepository juziWecomAccountBindingRepository,
        JuziAgentBindingService juziAgentBindingService,
        TenantContextAccessor tenantContextAccessor,
        @Named(TaskExecutors.BLOCKING) ExecutorService blockingExecutor
    ) {
        this.insightGenerationService = insightGenerationService;
        this.suggestionGenerationService = suggestionGenerationService;
        this.inboxConversationService = inboxConversationService;
        this.snapshotStore = snapshotStore;
        this.juziWecomAccountBindingRepository = juziWecomAccountBindingRepository;
        this.juziAgentBindingService = juziAgentBindingService;
        this.tenantContextAccessor = tenantContextAccessor;
        this.blockingExecutor = blockingExecutor;
    }

    @Override
    public CompletionStage<RefreshOutcome> refresh(RefreshRequest request) {
        return switch (request.section()) {
            case INSIGHT -> refreshInsight(request);
            case SUGGESTIONS -> refreshSuggestions(request);
        };
    }

    private CompletionStage<RefreshOutcome> refreshInsight(RefreshRequest request) {
        return CompletableFuture.supplyAsync(
            () -> tenantContextAccessor.withTenantId(request.tenantId(), () -> doRefreshInsight(request)),
            blockingExecutor
        );
    }

    private RefreshOutcome doRefreshInsight(RefreshRequest request) {
        InboxSidebarInsightGenerationService.GenerationResult result = insightGenerationService.generate(
            new InboxSidebarInsightGenerationService.GenerationRequest(
                request.tenantId(),
                request.conversationKey(),
                request.customerKey()
            )
        );
        if (!result.success()) {
            return RefreshOutcome.failed(
                result.failureReason(),
                route(result.providerCode(), result.modelCode()),
                result.usage()
            );
        }
        return RefreshOutcome.ready(
            result.payloadJson(),
            result.generatedAt(),
            route(result.providerCode(), result.modelCode()),
            result.usage()
        );
    }

    private CompletionStage<RefreshOutcome> refreshSuggestions(RefreshRequest request) {
        return CompletableFuture.supplyAsync(
            () -> tenantContextAccessor.withTenantId(request.tenantId(), () -> doRefreshSuggestions(request)),
            blockingExecutor
        );
    }

    private RefreshOutcome doRefreshSuggestions(RefreshRequest request) {
        InboxConversation conversation = inboxConversationService.getByConversationKey(request.conversationKey());
        InboxSidebarSnapshot snapshot = snapshotStore.find(request.tenantId(), request.conversationKey());
        if (conversation == null || snapshot == null) {
            return RefreshOutcome.failed("sidebar_snapshot_context_missing");
        }

        Optional<JuziAgentBinding> binding = resolveAgentBinding(request.tenantId(), conversation);
        if (binding.isEmpty()) {
            return RefreshOutcome.failed("sidebar_suggestion_route_unavailable");
        }

        JuziAgentBinding routeBinding = binding.get();
        SidebarSuggestionGenerationService.GenerationResult result = suggestionGenerationService.generate(
            new SidebarSuggestionGenerationService.GenerationRequest(
                request.tenantId(),
                request.conversationKey(),
                request.customerKey(),
                snapshot.getClaimState(),
                routeBinding.getAgentId(),
                routeBinding.getProviderCode(),
                routeBinding.getModelCode(),
                snapshot.getInsightJson()
            )
        );
        if (result.state() == InboxSidebarSuggestedRepliesState.HIDDEN) {
            return RefreshOutcome.skipped("unclaimed", route(routeBinding.getProviderCode(), routeBinding.getModelCode()), result.usage());
        }
        if (result.state() != InboxSidebarSuggestedRepliesState.READY) {
            return RefreshOutcome.failed(result.failureReason(), route(routeBinding.getProviderCode(), routeBinding.getModelCode()), result.usage());
        }
        return RefreshOutcome.ready(
            result.payloadJson(),
            System.currentTimeMillis(),
            route(routeBinding.getProviderCode(), routeBinding.getModelCode()),
            result.usage()
        );
    }

    private Optional<JuziAgentBinding> resolveAgentBinding(String tenantId, InboxConversation conversation) {
        if (conversation == null || conversation.getBotId() == null || conversation.getBotId().isBlank()) {
            return Optional.empty();
        }
        Optional<JuziWecomAccountBinding> wecomBinding = juziWecomAccountBindingRepository.findByTenantIdAndImBotId(tenantId, conversation.getBotId());
        if (wecomBinding.isEmpty()) {
            return Optional.empty();
        }
        return juziAgentBindingService.findEnabledByBindingId(wecomBinding.get().getId());
    }

    private String route(String providerCode, String modelCode) {
        if (providerCode == null || providerCode.isBlank() || modelCode == null || modelCode.isBlank()) {
            return "unknown";
        }
        return providerCode + "/" + modelCode;
    }
}
