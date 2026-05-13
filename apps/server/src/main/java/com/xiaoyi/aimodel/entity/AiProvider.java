package com.xiaoyi.aimodel.entity;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiMetadataSource;
import com.xiaoyi.aimodel.enums.AiProviderType;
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
    name = "xy_ai_provider",
    uniqueConstraints = @UniqueConstraint(name = "uniq_ai_provider_code", columnNames = {"provider_code"}),
    indexes = {
        @Index(name = "idx_ai_provider_status", columnList = "status")
    }
)
@Getter
@Setter
public class AiProvider extends BaseModel {

    @Column(name = "provider_code", nullable = false, length = 64)
    private String providerCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_type", nullable = false, length = 32)
    private AiProviderType providerType;

    @Column(name = "base_url", length = 512)
    private String baseUrl;

    @Column(name = "doc_url", length = 512)
    private String docUrl;

    @Column(name = "timeout_seconds", nullable = false)
    private Integer timeoutSeconds;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private AiConfigStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 16)
    private AiMetadataSource source = AiMetadataSource.MODELS_DEV;

    @Column(name = "description", length = 512)
    private String description;
}
