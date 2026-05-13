package com.xiaoyi.inbox.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public class InboxPinRequest extends InboxStateReasonRequest {
    private Boolean pinned;

    public Boolean getPinned() {
        return pinned;
    }

    public void setPinned(Boolean pinned) {
        this.pinned = pinned;
    }
}
