package com.xiaoyi.aimodel.entity;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
    name = "xy_ai_agent_tool_grant",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_ai_agent_tool_grant", columnNames = {"tenant_id", "agent_id", "tool_code"})
    },
    indexes = {
        @Index(name = "idx_ai_agent_tool_grant_agent", columnList = "agent_id"),
        @Index(name = "idx_ai_agent_tool_grant_tool", columnList = "tool_code"),
        @Index(name = "idx_ai_agent_tool_grant_status", columnList = "status")
    }
)
@Getter
@Setter
public class AiAgentToolGrant extends BaseModel {

    @Column(name = "agent_id", nullable = false, length = 36)
    private String agentId;

    @Column(name = "tool_code", nullable = false, length = 64)
    private String toolCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private AiConfigStatus status = AiConfigStatus.ENABLED;

    @Column(name = "constraints", columnDefinition = "text")
    private String constraints;

    @Column(name = "description", length = 512)
    private String description;
}
