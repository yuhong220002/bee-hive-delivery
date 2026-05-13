package com.xiaoyi.aimodel.entity;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "xy_ai_provider_auth",
    uniqueConstraints = @UniqueConstraint(
        name = "uniq_ai_provider_auth_tenant_provider_type",
        columnNames = {"tenant_id", "provider_code", "auth_type"}
    ),
    indexes = {
        @Index(name = "idx_ai_provider_auth_tenant_provider", columnList = "tenant_id,provider_code"),
        @Index(name = "idx_ai_provider_auth_status", columnList = "status")
    }
)
public class AiProviderAuth extends BaseModel {

    @Column(name = "provider_code", nullable = false, length = 64)
    private String providerCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_type", nullable = false, length = 32)
    private AiProviderAuthType authType;

    @Column(name = "auth_payload", nullable = false, columnDefinition = "text")
    private String authPayload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private AiConfigStatus status;

    @Column(name = "description", length = 512)
    private String description;

    public String getProviderCode() {
        return providerCode;
    }

    public void setProviderCode(String providerCode) {
        this.providerCode = providerCode;
    }

    public AiProviderAuthType getAuthType() {
        return authType;
    }

    public void setAuthType(AiProviderAuthType authType) {
        this.authType = authType;
    }

    public String getAuthPayload() {
        return authPayload;
    }

    public void setAuthPayload(String authPayload) {
        this.authPayload = authPayload;
    }

    public AiConfigStatus getStatus() {
        return status;
    }

    public void setStatus(AiConfigStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
