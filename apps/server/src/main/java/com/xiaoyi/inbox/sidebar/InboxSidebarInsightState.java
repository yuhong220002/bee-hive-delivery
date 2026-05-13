package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public enum InboxSidebarInsightState {
    PENDING("pending"),
    READY("ready"),
    FAILED("failed"),
    STALE("stale"),
    SKIPPED("skipped");

    private final String value;

    InboxSidebarInsightState(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    @JsonCreator
    public static InboxSidebarInsightState fromValue(String value) {
        for (InboxSidebarInsightState candidate : values()) {
            if (candidate.value.equalsIgnoreCase(value)) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("Unknown inbox sidebar insight state: " + value);
    }
}
