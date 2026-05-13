package com.xiaoyi.aimodel.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Serdeable
public record AiAgentCreateRequest(
    @NotBlank @Size(max = 64) String agentCode,
    @NotBlank @Size(max = 128) String agentName,
    @NotBlank @Size(max = 36) String personaId,
    @Size(max = 26) String replyStyleId,
    @Size(max = 512) String description
) {
}
