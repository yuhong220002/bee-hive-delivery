package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxSidebarProfileResponse(
    String displayName,
    String avatar,
    String tags,
    String level,
    String mood,
    String intent,
    String stage,
    String status
) {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public static InboxSidebarProfileResponse from(InboxCustomerProfile profile) {
        return from(profile, null);
    }

    public static InboxSidebarProfileResponse from(InboxCustomerProfile profile, String insightPayloadJson) {
        InsightTruth insightTruth = InsightTruth.fromPayload(insightPayloadJson);
        if (profile == null) {
            return new InboxSidebarProfileResponse(null, null, null, null, insightTruth.mood(), insightTruth.intent(), insightTruth.stage(), null);
        }

        return new InboxSidebarProfileResponse(
            profile.getDisplayName(),
            profile.getAvatar(),
            profile.getTagsJson(),
            profile.getLevel(),
            insightTruth.mood(),
            insightTruth.intent(),
            insightTruth.stage(),
            profile.getStatus()
        );
    }

    private record InsightTruth(String mood, String intent, String stage) {
        static InsightTruth fromPayload(String insightPayloadJson) {
            if (insightPayloadJson == null || insightPayloadJson.isBlank()) {
                return new InsightTruth(null, null, null);
            }
            try {
                JsonNode root = OBJECT_MAPPER.readTree(insightPayloadJson);
                if (!root.isObject()) {
                    return new InsightTruth(null, null, null);
                }
                return new InsightTruth(
                    textValue(root.get("mood")),
                    textValue(root.get("intent")),
                    textValue(root.get("stage"))
                );
            } catch (Exception ignored) {
                return new InsightTruth(null, null, null);
            }
        }

        private static String textValue(JsonNode node) {
            if (node == null || !node.isTextual()) {
                return null;
            }
            String value = node.asText();
            return value == null || value.isBlank() ? null : value.trim();
        }
    }
}
