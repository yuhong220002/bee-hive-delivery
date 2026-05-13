package com.xiaoyi.inbox.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public class InboxBlacklistRequest extends InboxStateReasonRequest {
    private Boolean blacklisted;

    public Boolean getBlacklisted() {
        return blacklisted;
    }

    public void setBlacklisted(Boolean blacklisted) {
        this.blacklisted = blacklisted;
    }
}
