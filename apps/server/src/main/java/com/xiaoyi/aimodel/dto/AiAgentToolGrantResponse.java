package com.xiaoyi.aimodel.dto;

import com.xiaoyi.aimodel.entity.AiAgentToolGrant;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record AiAgentToolGrantResponse(
    String id,
    String tenantId,
    String agentId,
    String toolCode,
    AiConfigStatus status,
    String constraints,
    String description,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
    public static AiAgentToolGrantResponse from(AiAgentToolGrant grant) {
        return new AiAgentToolGrantResponse(
            grant.getId(),
            grant.getTenantId(),
            grant.getAgentId(),
            grant.getToolCode(),
            grant.getStatus(),
            grant.getConstraints(),
            grant.getDescription(),
            grant.getCreatedTime(),
            grant.getUpdatedTime()
        );
    }
}
