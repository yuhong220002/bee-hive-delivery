package com.xiaoyi.customertag.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "CustomerTagGroup")
@Table(
    name = "xy_customer_tag_group",
    uniqueConstraints = @UniqueConstraint(name = "uniq_customer_tag_group_tenant_code", columnNames = {"tenant_id", "code"})
)
@Getter
@Setter
public class CustomerTagGroup extends BaseModel {

    @Column(name = "name", nullable = false, length = 64)
    private String name;

    @Column(name = "code", nullable = false, length = 64)
    private String code;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "sort", nullable = false)
    private Integer sort = 0;
}
