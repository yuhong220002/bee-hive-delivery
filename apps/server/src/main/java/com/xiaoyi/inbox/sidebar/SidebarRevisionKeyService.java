package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import jakarta.inject.Singleton;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

@Singleton
public class SidebarRevisionKeyService {
    public InboxSidebarClaimState resolveClaimState(InboxConversation conversation, long now) {
        if (conversation == null || conversation.getServiceMode() != InboxServiceMode.MANUAL) {
            return InboxSidebarClaimState.UNCLAIMED;
        }
        Long manualTakeoverUntil = conversation.getManualTakeoverUntil();
        return manualTakeoverUntil == null || manualTakeoverUntil > now
            ? InboxSidebarClaimState.CLAIMED
            : InboxSidebarClaimState.UNCLAIMED;
    }

    public boolean shouldGenerateSuggestions(InboxSidebarClaimState claimState) {
        return claimState == InboxSidebarClaimState.CLAIMED;
    }

    public String hashText(String value) {
        return sha256(normalizeKeyPart(value));
    }

    public String computeInsightRevisionKey(InsightRevisionInput input) {
        Objects.requireNonNull(input, "input must not be null");
        return sha256(String.join("|",
            normalizeKeyPart(input.tenantId()),
            normalizeKeyPart(input.conversationKey()),
            normalizeKeyPart(input.latestEligibleInboundMessageId()),
            normalizeKeyPart(input.latestEligibleInboundTextHash()),
            normalizeKeyPart(input.analysisPromptVersion()),
            normalizeKeyPart(input.profileVersion())
        ));
    }

    public String computeSuggestionRevisionKey(SuggestionRevisionInput input) {
        Objects.requireNonNull(input, "input must not be null");
        return sha256(String.join("|",
            normalizeKeyPart(input.insightRevisionKey()),
            normalizeKeyPart(input.claimState() == null ? null : input.claimState().value()),
            normalizeKeyPart(input.assignedAgentId()),
            normalizeKeyPart(input.juziAgentId()),
            normalizeKeyPart(input.providerCode()),
            normalizeKeyPart(input.modelCode()),
            normalizeKeyPart(input.personaVersion()),
            normalizeKeyPart(input.replyStyleVersion()),
            normalizeKeyPart(input.suggestionPromptVersion()),
            normalizeKeyPart(input.latestOutboundMessageId())
        ));
    }

    private String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    private String normalizeKeyPart(String value) {
        return value == null ? "" : value;
    }

    public record InsightRevisionInput(
        String tenantId,
        String conversationKey,
        String latestEligibleInboundMessageId,
        String latestEligibleInboundTextHash,
        String analysisPromptVersion,
        String profileVersion
    ) {
    }

    public record SuggestionRevisionInput(
        String insightRevisionKey,
        InboxSidebarClaimState claimState,
        String assignedAgentId,
        String juziAgentId,
        String providerCode,
        String modelCode,
        String personaVersion,
        String replyStyleVersion,
        String suggestionPromptVersion,
        String latestOutboundMessageId
    ) {
    }
}
