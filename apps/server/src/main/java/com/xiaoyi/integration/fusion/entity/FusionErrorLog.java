package com.xiaoyi.integration.fusion.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity(name = "FusionErrorLog")
@Table(
    name = "xy_fusion_error_log",
    indexes = {
        @Index(name = "idx_fusion_error_log_tenant_resolved_time", columnList = "tenant_id,resolved,created_time"),
        @Index(name = "idx_fusion_error_log_tenant_source_resource", columnList = "tenant_id,source_type,resource_type")
    }
)
@Getter
@Setter
public class FusionErrorLog extends BaseModel {
    @Column(name = "source_type", nullable = false, length = 32)
    private String sourceType;

    @Column(name = "resource_type", nullable = false, length = 32)
    private String resourceType;

    @Column(name = "raw_record_id", nullable = false, length = 26)
    private String rawRecordId;

    @Column(name = "source_record_id", nullable = false, length = 128)
    private String sourceRecordId;

    @Column(name = "error_type", nullable = false, length = 32)
    private String errorType;

    @Column(name = "error_message", nullable = false, columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "resolved", nullable = false)
    private boolean resolved;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "resolved_by", length = 26)
    private String resolvedBy;
}
