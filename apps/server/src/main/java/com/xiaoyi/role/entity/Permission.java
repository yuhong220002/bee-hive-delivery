package com.xiaoyi.role.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_permission")
@jakarta.persistence.Table(uniqueConstraints = {
    @jakarta.persistence.UniqueConstraint(name = "uniq_permission_tenant_code", columnNames = {"tenant_id", "permission_code"})
})
@Getter
@Setter
public class Permission extends BaseModel {

    @Column(name = "permission_code", nullable = false, length = 100)
    private String permissionCode;

    @Column(name = "permission_name", nullable = false, length = 100)
    private String permissionName;

    @Column(name = "category", nullable = false, length = 50)
    private String category;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
}
