package com.xiaoyi.inbox.config;

import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class InboxAccessGuard {
    private final InboxProperties inboxProperties;

    public boolean isInboxEnabled() {
        return inboxProperties.isEnabled();
    }

    public boolean isWriteEnabled() {
        return inboxProperties.isEnabled() && inboxProperties.getWrite().isEnabled();
    }

    public boolean isGatingEnabled() {
        return inboxProperties.isEnabled() && inboxProperties.getGating().isEnabled();
    }
}
