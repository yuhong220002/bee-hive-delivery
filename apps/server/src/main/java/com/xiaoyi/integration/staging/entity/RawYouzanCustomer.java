package com.xiaoyi.integration.staging.entity;

import com.xiaoyi.common.model.BaseModel;
import com.xiaoyi.integration.staging.enums.ExternalUseridStatus;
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

@Entity(name = "RawYouzanCustomer")
@Table(
    name = "xy_raw_youzan_customer",
    indexes = {
        @Index(name = "idx_raw_youzan_customer_tenant_status", columnList = "tenant_id,sync_status"),
        @Index(name = "idx_raw_youzan_customer_tenant_external", columnList = "tenant_id,external_userid")
    },
    uniqueConstraints = @UniqueConstraint(name = "uniq_raw_youzan_customer", columnNames = {"tenant_id", "source_config_id", "yz_open_id"})
)
@Getter
@Setter
public class RawYouzanCustomer extends BaseModel {
    @Column(name = "source_config_id", nullable = false, length = 26)
    private String sourceConfigId;

    @Column(name = "yz_open_id", nullable = false, length = 128)
    private String yzOpenId;

    @Column(name = "external_userid", length = 128)
    private String externalUserid;

    @Enumerated(EnumType.STRING)
    @Column(name = "external_userid_status", length = 16)
    private ExternalUseridStatus externalUseridStatus;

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
