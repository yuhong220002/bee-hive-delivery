package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public enum InboxSidebarClaimState {
    UNCLAIMED("unclaimed"),
    CLAIMED("claimed");

    private final String value;

    InboxSidebarClaimState(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    @JsonCreator
    public static InboxSidebarClaimState fromValue(String value) {
        for (InboxSidebarClaimState candidate : values()) {
            if (candidate.value.equalsIgnoreCase(value)) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("Unknown inbox sidebar claim state: " + value);
    }
}
