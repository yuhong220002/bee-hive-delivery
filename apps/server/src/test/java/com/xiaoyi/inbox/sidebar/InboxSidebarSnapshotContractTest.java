package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InboxSidebarSnapshotContractTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void responseShouldExposeOnlySidebarAggregateBlocksAndExcludeSensitiveProfileFields() throws Exception {
        InboxCustomerProfile profile = new InboxCustomerProfile();
        profile.setDisplayName("Amy");
        profile.setPhone("13800000000");
        profile.setWechatId("wechat-amy");
        profile.setAvatar("https://cdn.example.com/avatar.png");
        profile.setTagsJson("[\"VIP\",\"复购\"]");
        profile.setLevel("vip");
        profile.setMood("profile-positive-should-not-leak");
        profile.setIntent("profile-intent-should-not-leak");
        profile.setStage("profile-stage-should-not-leak");
        profile.setStatus("active");

        InboxSidebarSnapshot snapshot = new InboxSidebarSnapshot();
        snapshot.setConversationKey("conversation-1");
        snapshot.setCustomerKey("customer-1");
        snapshot.setClaimState(InboxSidebarClaimState.CLAIMED);
        snapshot.setInsightRevisionKey("insight-rev-1");
        snapshot.setSuggestionRevisionKey("suggestion-rev-1");
        snapshot.setInsightStatus(InboxSidebarInsightState.READY);
        snapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.HIDDEN);
        snapshot.setInsightJson("{\"mood\":\"urgent\",\"intent\":\"refund\",\"stage\":\"after_sales\",\"summary\":\"客户正在询价\"}");
        snapshot.setSuggestedRepliesJson("[]");
        snapshot.setFailureReason("refresh pending");
        snapshot.setGeneratedAt(1711612800000L);
        snapshot.setLastTriggeredAt(1711612810000L);
        snapshot.setExpiresAt(1711616400000L);

        InboxSidebarSnapshotResponse response = InboxSidebarSnapshotResponse.from(snapshot, profile);

        String json = objectMapper.writeValueAsString(response);

        assertTrue(json.contains("\"profile\""));
        assertTrue(json.contains("\"insight\""));
        assertTrue(json.contains("\"suggestedReplies\""));
        assertTrue(json.contains("\"status\""));
        assertTrue(json.contains("\"state\":\"ready\""));
        assertTrue(json.contains("\"state\":\"hidden\""));
        assertTrue(json.contains("\"claimState\":\"claimed\""));
        assertFalse(json.contains("phone"));
        assertFalse(json.contains("wechatId"));
        assertEquals("Amy", response.profile().displayName());
        assertEquals("[\"VIP\",\"复购\"]", response.profile().tags());
        assertEquals("urgent", response.profile().mood());
        assertEquals("refund", response.profile().intent());
        assertEquals("after_sales", response.profile().stage());
    }

    @Test
    void snapshotEntityShouldPinRequiredPersistenceFieldsAndDefaultStates() {
        Set<String> fieldNames = Arrays.stream(InboxSidebarSnapshot.class.getDeclaredFields())
            .map(Field::getName)
            .collect(Collectors.toSet());

        assertTrue(fieldNames.containsAll(Set.of(
            "conversationKey",
            "customerKey",
            "claimState",
            "insightRevisionKey",
            "suggestionRevisionKey",
            "insightStatus",
            "suggestionStatus",
            "insightJson",
            "suggestedRepliesJson",
            "failureReason",
            "generatedAt",
            "lastTriggeredAt",
            "expiresAt"
        )));

        InboxSidebarSnapshot snapshot = new InboxSidebarSnapshot();
        assertEquals(InboxSidebarClaimState.UNCLAIMED, snapshot.getClaimState());
        assertEquals(InboxSidebarInsightState.PENDING, snapshot.getInsightStatus());
        assertEquals(InboxSidebarSuggestedRepliesState.HIDDEN, snapshot.getSuggestionStatus());
    }

    @Test
    void sectionStateEnumsShouldMatchV1ContractValues() {
        assertEquals(
            Set.of("pending", "ready", "failed", "stale", "skipped"),
            Arrays.stream(InboxSidebarInsightState.values()).map(InboxSidebarInsightState::value).collect(Collectors.toSet())
        );
        assertEquals(
            Set.of("hidden", "pending", "ready", "failed", "stale"),
            Arrays.stream(InboxSidebarSuggestedRepliesState.values()).map(InboxSidebarSuggestedRepliesState::value).collect(Collectors.toSet())
        );
    }
}
