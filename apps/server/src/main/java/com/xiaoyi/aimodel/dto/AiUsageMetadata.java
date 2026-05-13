package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record AiUsageMetadata(
    Long inputTokens,
    Long outputTokens,
    Integer promptChars,
    Integer responseChars,
    Integer historyMessageCount
) {
    public static AiUsageMetadata unavailable(Integer promptChars, Integer responseChars, Integer historyMessageCount) {
        return new AiUsageMetadata(null, null, promptChars, responseChars, historyMessageCount);
    }
}
