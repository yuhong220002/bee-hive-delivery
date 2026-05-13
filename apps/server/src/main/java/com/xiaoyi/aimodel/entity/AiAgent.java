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
    name = "xy_ai_agent",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uniq_ai_agent_tenant_code",
            columnNames = {"tenant_id", "agent_code"}
        )
    },
    indexes = {
        @Index(name = "idx_ai_agent_code", columnList = "agent_code"),
        @Index(name = "idx_ai_agent_status", columnList = "status")
    }
)
@Getter
@Setter
public class AiAgent extends BaseModel {

    /**
     * Agent 唯一编码（租户内唯一）
     */
    @Column(name = "agent_code", nullable = false, length = 64)
    private String agentCode;

    /**
     * Agent 显示名称
     */
    @Column(name = "agent_name", nullable = false, length = 128)
    private String agentName;

    @Column(name = "persona_id", nullable = false, length = 36)
    private String personaId;

    @Column(name = "reply_style_id", length = 26)
    private String replyStyleId;

    /**
     * Agent 状态
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private AiConfigStatus status = AiConfigStatus.ENABLED;

    /**
     * 描述
     */
    @Column(name = "description", length = 512)
    private String description;

    /**
     * 检查 Agent 是否可用
     */
    public boolean isEnabled() {
        return status == AiConfigStatus.ENABLED;
    }
}
