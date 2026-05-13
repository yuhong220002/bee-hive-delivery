package com.xiaoyi.tenant.entity;

import com.xiaoyi.common.model.BaseModel;
import com.xiaoyi.tenant.enums.TenantStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_tenant")
@Table(uniqueConstraints = {
    @UniqueConstraint(name = "uniq_tenant_id", columnNames = {"tenant_id"})
})
@Getter
@Setter
public class Tenant extends BaseModel {

    @Column(name = "name")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private TenantStatus status = TenantStatus.ACTIVE;

}
