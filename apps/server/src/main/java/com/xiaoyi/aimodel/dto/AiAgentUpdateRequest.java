package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.Size;

@Serdeable
public record AiAgentUpdateRequest(
    @Size(max = 128) String agentName,
    @Size(max = 36) String personaId,
    @Size(max = 26) String replyStyleId,
    Boolean clearReplyStyle,
    @Size(max = 512) String description
) {
}
