package com.xiaoyi.inbox.sidebar;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxSidebarStatusResponse(
    String conversationKey,
    String customerKey,
    InboxSidebarClaimState claimState,
    String insightRevisionKey,
    String suggestionRevisionKey,
    String failureReason,
    Long generatedAt,
    Long lastTriggeredAt,
    Long expiresAt
) {
}
