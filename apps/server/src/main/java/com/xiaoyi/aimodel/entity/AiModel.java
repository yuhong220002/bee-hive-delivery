package com.xiaoyi.aimodel.entity;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiMetadataSource;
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
    name = "xy_ai_model",
    uniqueConstraints = @UniqueConstraint(
        name = "uniq_ai_model_provider_code_model_code",
        columnNames = {"provider_code", "model_code"}
    ),
    indexes = {
        @Index(name = "idx_ai_model_model_code", columnList = "model_code"),
        @Index(name = "idx_ai_model_status", columnList = "status")
    }
)
@Getter
@Setter
public class AiModel extends BaseModel {

    @Column(name = "model_code", nullable = false, length = 128)
    private String modelCode;

    @Column(name = "provider_code", nullable = false, length = 64)
    private String providerCode;

    @Column(name = "model_name", nullable = false, length = 128)
    private String modelName;

    @Column(name = "capability", nullable = false, length = 64)
    private String capability;

    @Column(name = "context_window")
    private Integer contextWindow;

    @Column(name = "output_limit")
    private Integer outputLimit;

    @Column(name = "reasoning")
    private Boolean reasoning;

    @Column(name = "tool_call")
    private Boolean toolCall;

    @Column(name = "cost_input", precision = 10, scale = 4)
    private BigDecimal costInput;

    @Column(name = "cost_output", precision = 10, scale = 4)
    private BigDecimal costOutput;

    @Column(name = "temperature_default")
    private Double temperatureDefault;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private AiConfigStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 16)
    private AiMetadataSource source = AiMetadataSource.MODELS_DEV;
}
