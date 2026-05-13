package com.xiaoyi.aimodel.entity;

import com.xiaoyi.aimodel.enums.AiConfigCategory;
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

import java.math.BigDecimal;

@Entity
@Table(
    name = "xy_ai_persona",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_ai_persona_code", columnNames = {"persona_code"})
    },
    indexes = {
        @Index(name = "idx_ai_persona_status", columnList = "status")
    }
)
@Getter
@Setter
public class AiPersona extends BaseModel {

    @Column(name = "persona_code", nullable = false, length = 64)
    private String personaCode;

    @Column(name = "persona_name", nullable = false, length = 128)
    private String personaName;

    @Column(name = "system_prompt", columnDefinition = "text")
    private String systemPrompt;

    @Column(name = "temperature", precision = 3, scale = 2)
    private BigDecimal temperature;

    @Column(name = "max_tokens")
    private Integer maxTokens;

    @Column(name = "max_history_messages")
    private Integer maxHistoryMessages;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 32)
    private AiConfigCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private AiConfigStatus status = AiConfigStatus.ENABLED;

    @Column(name = "description", length = 512)
    private String description;
}
