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
    name = "xy_ai_tool_definition",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_ai_tool_definition_code", columnNames = {"tool_code"})
    },
    indexes = {
        @Index(name = "idx_ai_tool_definition_status", columnList = "status")
    }
)
@Getter
@Setter
public class AiToolDefinition extends BaseModel {

    @Column(name = "tool_code", nullable = false, length = 64)
    private String toolCode;

    @Column(name = "tool_name", nullable = false, length = 128)
    private String toolName;

    @Column(name = "risk_level", nullable = false, length = 16)
    private String riskLevel = "LOW";

    @Column(name = "side_effect", nullable = false)
    private Boolean sideEffect = false;

    @Column(name = "input_schema", columnDefinition = "text")
    private String inputSchema;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private AiConfigStatus status = AiConfigStatus.ENABLED;

    @Column(name = "description", length = 512)
    private String description;
}
