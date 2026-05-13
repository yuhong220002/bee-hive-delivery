package com.xiaoyi.role.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_role")
@jakarta.persistence.Table(uniqueConstraints = {
    @jakarta.persistence.UniqueConstraint(name = "uniq_role_tenant_name", columnNames = {"tenant_id", "role_name"})
})
@Getter
@Setter
public class Role extends BaseModel {

    @Column(name = "role_name", nullable = false, length = 50)
    private String roleName;

    @Column(name = "description", columnDefinition = "text")
    private String description;
}
