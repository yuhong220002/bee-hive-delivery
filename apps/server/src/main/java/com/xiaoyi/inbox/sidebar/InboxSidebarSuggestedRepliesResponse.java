package com.xiaoyi.inbox.sidebar;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxSidebarSuggestedRepliesResponse(InboxSidebarSuggestedRepliesState state, String payload) {
}
