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

@Entity(name = "RawYouzanTag")
@Table(
    name = "xy_raw_youzan_tag",
    indexes = @Index(name = "idx_raw_youzan_tag_tenant_status", columnList = "tenant_id,sync_status"),
    uniqueConstraints = @UniqueConstraint(name = "uniq_raw_youzan_tag", columnNames = {"tenant_id", "source_config_id", "tag_type", "source_tag_id"})
)
@Getter
@Setter
public class RawYouzanTag extends BaseModel {
    @Column(name = "source_config_id", nullable = false, length = 26)
    private String sourceConfigId;

    @Column(name = "tag_type", nullable = false, length = 16)
    private String tagType;

    @Column(name = "source_tag_id", nullable = false, length = 128)
    private String sourceTagId;

    @Column(name = "group_id", length = 128)
    private String groupId;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_status", nullable = false, length = 16)
    private RawSyncStatus syncStatus = RawSyncStatus.PENDING;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
}
