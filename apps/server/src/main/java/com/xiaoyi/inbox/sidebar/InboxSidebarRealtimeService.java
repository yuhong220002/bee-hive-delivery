package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxCustomerProfileService;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
public class InboxSidebarRealtimeService {
    static final String SUGGESTION_PROMPT_VERSION = "sidebar-suggestion-v1";

    private final InboxConversationService inboxConversationService;
    private final InboxCustomerProfileService inboxCustomerProfileService;
    private final ChatMessageRepository chatMessageRepository;
    private final SidebarRefreshEligibilityService eligibilityService;
    private final SidebarRevisionKeyService revisionKeyService;
    private final InboxSidebarRefreshCoordinator refreshCoordinator;
    private final InboxSidebarObservabilityRecorder observabilityRecorder;
    private final JuziWecomAccountBindingRepository juziWecomAccountBindingRepository;
    private final JuziAgentBindingService juziAgentBindingService;
    private final AiAgentService aiAgentService;
    private final TenantContextAccessor tenantContextAccessor;

    public InboxSidebarSnapshotResponse fetchSnapshot(String conversationKey) {
        InboxConversation conversation = inboxConversationService.getByConversationKey(conversationKey);
        if (conversation == null) {
            return null;
        }
        RefreshInputs inputs = buildRefreshInputs(conversation);
        InboxSidebarSnapshot snapshot = refreshCoordinator.currentSnapshot(inputs.tenantId(), conversationKey);
        if (snapshot == null) {
            snapshot = refreshCoordinator.ensureSnapshotForRead(inputs.toRefreshContext());
        } else {
            observabilityRecorder.recordCacheHit(inputs.tenantId(), conversationKey, InboxSidebarRefreshSection.INSIGHT, snapshot.getInsightRevisionKey());
            if (snapshot.getClaimState() == InboxSidebarClaimState.CLAIMED) {
                observabilityRecorder.recordCacheHit(
                    inputs.tenantId(),
                    conversationKey,
                    InboxSidebarRefreshSection.SUGGESTIONS,
                    snapshot.getSuggestionRevisionKey()
                );
            }
        }
        return InboxSidebarSnapshotResponse.from(snapshot, inputs.profile());
    }

    public InboxSidebarSnapshotResponse refreshInsight(String conversationKey) {
        return refreshInsight(conversationKey, null);
    }

    public InboxSidebarSnapshotResponse refreshInsight(String conversationKey, String operatorId) {
        InboxConversation conversation = inboxConversationService.getByConversationKey(conversationKey);
        if (conversation == null) {
            return null;
        }
        RefreshInputs inputs = buildRefreshInputs(conversation);
        if (operatorId != null && !operatorId.isBlank()) {
            observabilityRecorder.auditManualRefresh(
                inputs.tenantId(),
                operatorId,
                conversationKey,
                InboxSidebarRefreshSection.INSIGHT,
                inputs.refreshContext().insightRevisionKey(),
                System.currentTimeMillis()
            );
        }
        InboxSidebarSnapshot snapshot = refreshCoordinator.refreshInsightManually(inputs.toRefreshContext());
        return InboxSidebarSnapshotResponse.from(snapshot, inputs.profile());
    }

    public InboxSidebarSnapshotResponse refreshSuggestions(String conversationKey) {
        return refreshSuggestions(conversationKey, null);
    }

    public InboxSidebarSnapshotResponse refreshSuggestions(String conversationKey, String operatorId) {
        InboxConversation conversation = inboxConversationService.getByConversationKey(conversationKey);
        if (conversation == null) {
            return null;
        }
        RefreshInputs inputs = buildRefreshInputs(conversation);
        if (operatorId != null && !operatorId.isBlank()) {
            observabilityRecorder.auditManualRefresh(
                inputs.tenantId(),
                operatorId,
                conversationKey,
                InboxSidebarRefreshSection.SUGGESTIONS,
                inputs.refreshContext().suggestionRevisionKey(),
                System.currentTimeMillis()
            );
        }
        InboxSidebarSnapshot snapshot = refreshCoordinator.refreshSuggestionsManually(inputs.toRefreshContext());
        if (snapshot.getClaimState() != InboxSidebarClaimState.CLAIMED) {
            observabilityRecorder.recordSkipped(
                inputs.tenantId(),
                conversationKey,
                InboxSidebarRefreshSection.SUGGESTIONS,
                inputs.refreshContext().suggestionRevisionKey(),
                "unclaimed"
            );
        }
        return InboxSidebarSnapshotResponse.from(snapshot, inputs.profile());
    }

    public void onConversationProjected(ChatMessage message, InboxConversation conversation, boolean profileVersionChanged) {
        if (message == null || conversation == null) {
            return;
        }
        RefreshInputs inputs = buildRefreshInputs(conversation);
        if (isEligibleOutbound(message)) {
            refreshCoordinator.onMessageSent(new InboxSidebarRefreshCoordinator.MessageSentContext(
                inputs.tenantId(),
                conversation.getConversationKey(),
                conversation.getCustomerKey(),
                conversation,
                inputs.refreshContext().suggestionRevisionKey()
            ));
            return;
        }
        if (isMeaningfulInboundCandidate(message)) {
            refreshCoordinator.onMeaningfulInboundMessage(message, inputs.toRefreshContext());
            return;
        }
        if (profileVersionChanged) {
            refreshCoordinator.onProfileVersionChanged(new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                inputs.tenantId(),
                conversation.getConversationKey(),
                conversation.getCustomerKey(),
                conversation,
                inputs.refreshContext().insightRevisionKey()
            ));
        }
    }

    public void onMessageSent(InboxConversation conversation) {
        if (conversation == null) {
            return;
        }
        RefreshInputs inputs = buildRefreshInputs(conversation);
        refreshCoordinator.onMessageSent(new InboxSidebarRefreshCoordinator.MessageSentContext(
            inputs.tenantId(),
            conversation.getConversationKey(),
            conversation.getCustomerKey(),
            conversation,
            inputs.refreshContext().suggestionRevisionKey()
        ));
    }

    public void onConversationStateChanged(InboxConversation beforeConversation, InboxConversation afterConversation) {
        if (beforeConversation == null || afterConversation == null) {
            return;
        }
        RefreshInputs inputs = buildRefreshInputs(afterConversation);
        refreshCoordinator.onConversationStateChanged(new InboxSidebarRefreshCoordinator.ConversationStateChangeContext(
            inputs.tenantId(),
            afterConversation.getConversationKey(),
            afterConversation.getCustomerKey(),
            beforeConversation,
            afterConversation,
            inputs.refreshContext().suggestionRevisionKey()
        ));
    }

    private RefreshInputs buildRefreshInputs(InboxConversation conversation) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        InboxCustomerProfile profile = inboxCustomerProfileService.getByCustomerKey(conversation.getCustomerKey());
        List<ChatMessage> recentMessages = chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc(
            conversation.getConversationKey(),
            tenantId
        );
        LatestEligibleInbound latestEligibleInbound = findLatestEligibleInbound(recentMessages);
        String insightRevisionKey = revisionKeyService.computeInsightRevisionKey(new SidebarRevisionKeyService.InsightRevisionInput(
            tenantId,
            conversation.getConversationKey(),
            latestEligibleInbound == null ? null : latestEligibleInbound.messageId(),
            latestEligibleInbound == null ? null : revisionKeyService.hashText(latestEligibleInbound.normalizedText()),
            InboxSidebarInsightGenerationService.PROMPT_VERSION,
            buildProfileVersion(profile)
        ));
        InboxSidebarClaimState claimState = revisionKeyService.resolveClaimState(conversation, System.currentTimeMillis());
        SuggestionRoute route = resolveSuggestionRoute(tenantId, conversation);
        String suggestionRevisionKey = revisionKeyService.computeSuggestionRevisionKey(new SidebarRevisionKeyService.SuggestionRevisionInput(
            insightRevisionKey,
            claimState,
            conversation.getAssignedAgentId(),
            route.agentId(),
            route.providerCode(),
            route.modelCode(),
            route.personaVersion(),
            route.replyStyleVersion(),
            SUGGESTION_PROMPT_VERSION,
            findLatestOutboundMessageId(recentMessages)
        ));
        return new RefreshInputs(tenantId, profile, new InboxSidebarRefreshCoordinator.RefreshContext(
            tenantId,
            conversation.getConversationKey(),
            conversation.getCustomerKey(),
            conversation,
            insightRevisionKey,
            suggestionRevisionKey
        ));
    }

    private LatestEligibleInbound findLatestEligibleInbound(List<ChatMessage> messages) {
        if (messages == null) {
            return null;
        }
        for (ChatMessage message : messages) {
            SidebarRefreshEligibilityService.EligibilityResult result = eligibilityService.evaluate(message);
            if (result.eligible()) {
                return new LatestEligibleInbound(message.getId(), result.normalizedText());
            }
        }
        return null;
    }

    private String buildProfileVersion(InboxCustomerProfile profile) {
        if (profile == null) {
            return revisionKeyService.hashText("sidebar-profile-empty");
        }
        return revisionKeyService.hashText(String.join("|",
            valueOrEmpty(profile.getTagsJson()),
            valueOrEmpty(profile.getStatus()),
            valueOrEmpty(profile.getLevel())
        ));
    }

    private String findLatestOutboundMessageId(List<ChatMessage> messages) {
        if (messages == null) {
            return null;
        }
        for (ChatMessage message : messages) {
            if (isEligibleOutbound(message)) {
                return message.getId();
            }
        }
        return null;
    }

    private boolean isEligibleOutbound(ChatMessage message) {
        if (message == null) {
            return false;
        }
        if (message.getDirection() != ChatMessageDirection.OUTBOUND) {
            return false;
        }
        if (message.getSenderRole() != ChatSenderRole.AGENT && message.getSenderRole() != ChatSenderRole.AI) {
            return false;
        }
        if (Boolean.TRUE.equals(message.getRecalled()) || message.getMessageType() != ChatMessageType.TEXT) {
            return false;
        }
        return eligibilityService.normalizeText(message.getTextContent()) != null;
    }

    private SuggestionRoute resolveSuggestionRoute(String tenantId, InboxConversation conversation) {
        if (conversation == null || conversation.getBotId() == null || conversation.getBotId().isBlank()) {
            return SuggestionRoute.empty();
        }
        Optional<JuziWecomAccountBinding> wecomBinding = juziWecomAccountBindingRepository.findByTenantIdAndImBotId(tenantId, conversation.getBotId());
        if (wecomBinding.isEmpty()) {
            return SuggestionRoute.empty();
        }
        Optional<JuziAgentBinding> binding = juziAgentBindingService.findEnabledByBindingId(wecomBinding.get().getId());
        if (binding.isEmpty()) {
            return SuggestionRoute.empty();
        }
        JuziAgentBinding routeBinding = binding.get();
        AiAgent agent = aiAgentService.findById(routeBinding.getAgentId()).orElse(null);
        return new SuggestionRoute(
            routeBinding.getAgentId(),
            routeBinding.getProviderCode(),
            routeBinding.getModelCode(),
            agent == null ? null : agent.getPersonaId(),
            agent == null ? null : agent.getReplyStyleId()
        );
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private boolean isMeaningfulInboundCandidate(ChatMessage message) {
        if (message == null) {
            return false;
        }
        return message.getDirection() == ChatMessageDirection.INBOUND
            && message.getSenderRole() == ChatSenderRole.CUSTOMER
            && message.getMessageType() == ChatMessageType.TEXT;
    }

    private record RefreshInputs(
        String tenantId,
        InboxCustomerProfile profile,
        InboxSidebarRefreshCoordinator.RefreshContext refreshContext
    ) {
        InboxSidebarRefreshCoordinator.RefreshContext toRefreshContext() {
            return refreshContext;
        }
    }

    private record SuggestionRoute(
        String agentId,
        String providerCode,
        String modelCode,
        String personaVersion,
        String replyStyleVersion
    ) {
        static SuggestionRoute empty() {
            return new SuggestionRoute(null, null, null, null, null);
        }
    }

    private record LatestEligibleInbound(String messageId, String normalizedText) {
    }
}
