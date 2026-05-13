package com.xiaoyi.inbox.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public class InboxTakeoverRequest {
    private Long manualTakeoverUntil;
    private String reason;

    public Long getManualTakeoverUntil() {
        return manualTakeoverUntil;
    }

    public void setManualTakeoverUntil(Long manualTakeoverUntil) {
        this.manualTakeoverUntil = manualTakeoverUntil;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
