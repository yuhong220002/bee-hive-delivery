package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxSidebarSnapshotResponse(
    InboxSidebarProfileResponse profile,
    InboxSidebarInsightResponse insight,
    InboxSidebarSuggestedRepliesResponse suggestedReplies,
    InboxSidebarStatusResponse status
) {
    public static InboxSidebarSnapshotResponse from(InboxSidebarSnapshot snapshot, InboxCustomerProfile profile) {
        return new InboxSidebarSnapshotResponse(
            InboxSidebarProfileResponse.from(profile, snapshot == null ? null : snapshot.getInsightJson()),
            new InboxSidebarInsightResponse(snapshot.getInsightStatus(), snapshot.getInsightJson()),
            new InboxSidebarSuggestedRepliesResponse(snapshot.getSuggestionStatus(), snapshot.getSuggestedRepliesJson()),
            new InboxSidebarStatusResponse(
                snapshot.getConversationKey(),
                snapshot.getCustomerKey(),
                snapshot.getClaimState(),
                snapshot.getInsightRevisionKey(),
                snapshot.getSuggestionRevisionKey(),
                snapshot.getFailureReason(),
                snapshot.getGeneratedAt(),
                snapshot.getLastTriggeredAt(),
                snapshot.getExpiresAt()
            )
        );
    }
}
