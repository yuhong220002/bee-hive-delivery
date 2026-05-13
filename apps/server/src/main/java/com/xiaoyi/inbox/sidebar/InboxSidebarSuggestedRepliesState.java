package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public enum InboxSidebarSuggestedRepliesState {
    HIDDEN("hidden"),
    PENDING("pending"),
    READY("ready"),
    FAILED("failed"),
    STALE("stale");

    private final String value;

    InboxSidebarSuggestedRepliesState(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    @JsonCreator
    public static InboxSidebarSuggestedRepliesState fromValue(String value) {
        for (InboxSidebarSuggestedRepliesState candidate : values()) {
            if (candidate.value.equalsIgnoreCase(value)) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("Unknown inbox sidebar suggested replies state: " + value);
    }
}
