package com.xiaoyi.integration.staging.entity;

import com.xiaoyi.common.model.BaseModel;
import com.xiaoyi.integration.staging.enums.RawSyncStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity(name = "RawWeworkContact")
@Table(
    name = "xy_raw_wework_contact",
    indexes = @Index(name = "idx_raw_wework_contact_tenant_status", columnList = "tenant_id,sync_status"),
    uniqueConstraints = @UniqueConstraint(name = "uniq_raw_wework_contact", columnNames = {"tenant_id", "source_config_id", "external_userid"})
)
@Getter
@Setter
public class RawWeworkContact extends BaseModel {
    @Column(name = "source_config_id", nullable = false, length = 26)
    private String sourceConfigId;

    @Column(name = "external_userid", nullable = false, length = 128)
    private String externalUserid;

    @Column(name = "source_updated_at")
    private LocalDateTime sourceUpdatedAt;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_status", nullable = false, length = 16)
    private RawSyncStatus syncStatus = RawSyncStatus.PENDING;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
}
