package com.xiaoyi.site.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.site.enums.TenantSourceBindingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity(name = "xy_tenant_source_binding")
@Table(uniqueConstraints = {
    @UniqueConstraint(name = "uniq_tenant_source_binding_invite", columnNames = {"registration_invite_id"})
})
@Getter
@Setter
public class TenantSourceBinding {

    @Id
    private String id;

    @Column(name = "tenant_id", nullable = false, length = 26)
    private String tenantId;

    @Column(name = "registration_invite_id", nullable = false, length = 26)
    private String registrationInviteId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private TenantSourceBindingStatus status = TenantSourceBindingStatus.ACTIVE;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "bound_at", nullable = false)
    private LocalDateTime boundAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "created_time", nullable = false)
    private LocalDateTime createdTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "updated_time", nullable = false)
    private LocalDateTime updatedTime;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (id == null) {
            id = UlidCreator.getUlid().toString();
        }
        if (boundAt == null) {
            boundAt = now;
        }
        if (createdTime == null) {
            createdTime = now;
        }
        if (updatedTime == null) {
            updatedTime = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedTime = LocalDateTime.now();
    }
}
