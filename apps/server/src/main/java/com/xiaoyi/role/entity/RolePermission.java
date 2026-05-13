package com.xiaoyi.role.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_role_permission")
@Getter
@Setter
public class RolePermission extends BaseModel {

    @Column(name = "role_id", nullable = false, length = 64)
    private String roleId;

    @Column(name = "permission_id", nullable = false, length = 64)
    private String permissionId;
}
