package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InboxSidebarRevisionKeyServiceTest {
    private SidebarRevisionKeyService service;

    @BeforeEach
    void setUp() {
        service = new SidebarRevisionKeyService();
    }

    @Test
    void shouldComputeInsightRevisionKeyWithExactFieldOrder() {
        String textHash = service.hashText("客户催物流");

        String key = service.computeInsightRevisionKey(new SidebarRevisionKeyService.InsightRevisionInput(
            "tenant-a",
            "conversation-1",
            "msg-9",
            textHash,
            "analysis-v1",
            "profile-v3"
        ));

        assertEquals("c949230ee0fb645de0859421206014cb2daf54616382cb22db373084fd528d31", textHash);
        assertEquals("8572bf4d088eb18b6236a985e0e28648245f870741889fa9bad4ba4790dfa9ee", key);
    }

    @Test
    void shouldRotateInsightRevisionKeyWhenLatestEligibleMessageChanges() {
        String firstKey = service.computeInsightRevisionKey(new SidebarRevisionKeyService.InsightRevisionInput(
            "tenant-a",
            "conversation-1",
            "msg-1",
            service.hashText("物流到哪了"),
            "analysis-v1",
            "profile-v1"
        ));
        String secondKey = service.computeInsightRevisionKey(new SidebarRevisionKeyService.InsightRevisionInput(
            "tenant-a",
            "conversation-1",
            "msg-2",
            service.hashText("退款怎么处理"),
            "analysis-v1",
            "profile-v1"
        ));

        assertNotEquals(firstKey, secondKey);
    }

    @Test
    void shouldResolveClaimStateUsingManualTakeoverWindow() {
        InboxConversation manualActive = buildConversation(InboxServiceMode.MANUAL, 1_800_000_000_000L);
        InboxConversation manualExpired = buildConversation(InboxServiceMode.MANUAL, 1_700_000_000_000L);
        InboxConversation aiConversation = buildConversation(InboxServiceMode.AI, null);

        assertEquals(InboxSidebarClaimState.CLAIMED, service.resolveClaimState(manualActive, 1_750_000_000_000L));
        assertEquals(InboxSidebarClaimState.UNCLAIMED, service.resolveClaimState(manualExpired, 1_750_000_000_000L));
        assertEquals(InboxSidebarClaimState.UNCLAIMED, service.resolveClaimState(aiConversation, 1_750_000_000_000L));
    }

    @Test
    void shouldTreatManualWithoutExpiryAsClaimed() {
        InboxConversation conversation = buildConversation(InboxServiceMode.MANUAL, null);

        assertEquals(InboxSidebarClaimState.CLAIMED, service.resolveClaimState(conversation, 1_750_000_000_000L));
    }

    @Test
    void shouldComputeSuggestionRevisionKeyForUnclaimedConversationButKeepGenerationDisabled() {
        String suggestionKey = service.computeSuggestionRevisionKey(new SidebarRevisionKeyService.SuggestionRevisionInput(
            "insight-rev-1",
            InboxSidebarClaimState.UNCLAIMED,
            null,
            "juzi-agent-1",
            "provider-a",
            "model-b",
            "persona-v2",
            "reply-style-v1",
            "suggestion-v3",
            "outbound-7"
        ));

        assertEquals("abb86638dc87af7b8ce1a9d0e924eb404a957ed3bf8aeb435e8a9000447a5dea", suggestionKey);
        assertFalse(service.shouldGenerateSuggestions(InboxSidebarClaimState.UNCLAIMED));
        assertTrue(service.shouldGenerateSuggestions(InboxSidebarClaimState.CLAIMED));
    }

    private InboxConversation buildConversation(InboxServiceMode serviceMode, Long manualTakeoverUntil) {
        InboxConversation conversation = new InboxConversation();
        conversation.setServiceMode(serviceMode);
        conversation.setManualTakeoverUntil(manualTakeoverUntil);
        return conversation;
    }
}
