package com.xiaoyi.juzi.entity;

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

@Entity(name = "xy_juzi_agent_binding")
@Table(
    name = "xy_juzi_agent_binding",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uniq_juzi_agent_binding_tenant_binding",
            columnNames = {"tenant_id", "juzi_binding_id"}
        )
    },
    indexes = {
        @Index(name = "idx_juzi_agent_binding_binding", columnList = "juzi_binding_id"),
        @Index(name = "idx_juzi_agent_binding_agent", columnList = "agent_id"),
        @Index(name = "idx_juzi_agent_binding_provider", columnList = "provider_code"),
        @Index(name = "idx_juzi_agent_binding_model", columnList = "model_code"),
        @Index(name = "idx_juzi_agent_binding_status", columnList = "status")
    }
)
@Getter
@Setter
public class JuziAgentBinding extends BaseModel {

    @Column(name = "juzi_binding_id", nullable = false, length = 255)
    private String bindingId;

    @Column(name = "agent_id", nullable = false, length = 36)
    private String agentId;

    @Column(name = "provider_code", nullable = false, length = 64)
    private String providerCode;

    @Column(name = "model_code", nullable = false, length = 128)
    private String modelCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private JuziAgentBindingStatus status = JuziAgentBindingStatus.ENABLED;

    @Column(name = "description", length = 512)
    private String description;

    public boolean isEnabled() {
        return status == JuziAgentBindingStatus.ENABLED;
    }
}
