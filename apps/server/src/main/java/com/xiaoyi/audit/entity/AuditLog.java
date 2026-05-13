package com.xiaoyi.audit.entity;

import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_audit_log")
@Getter
@Setter
public class AuditLog extends BaseModel {

    @Column(name = "actor_id", nullable = false, length = 64)
    private String actorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 32)
    private AuditAction action;

    @Column(name = "actor_type", nullable = false, length = 32)
    private String actorType;

    @Column(name = "resource_type", nullable = false, length = 64)
    private String resourceType;

    @Column(name = "target_type", nullable = false, length = 100)
    private String targetType;

    @Column(name = "target_id", length = 64)
    private String targetId;

    @Column(name = "request_id", length = 64)
    private String requestId;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;
}
