package com.xiaoyi.inbox.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public class InboxStateReasonRequest {
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
