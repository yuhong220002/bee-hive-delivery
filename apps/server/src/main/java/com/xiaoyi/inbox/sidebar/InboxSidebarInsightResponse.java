package com.xiaoyi.inbox.sidebar;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxSidebarInsightResponse(InboxSidebarInsightState state, String payload) {
}
