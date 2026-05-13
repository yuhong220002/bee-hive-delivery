package com.xiaoyi.customertag.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "CustomerTag")
@Table(
    name = "xy_customer_tag",
    indexes = @Index(name = "idx_customer_tag_tenant_group", columnList = "tenant_id,group_id"),
    uniqueConstraints = @UniqueConstraint(name = "uniq_customer_tag_tenant_source_code", columnNames = {"tenant_id", "source_type", "code"})
)
@Getter
@Setter
public class CustomerTag extends BaseModel {

    @Column(name = "group_id", nullable = false, length = 64)
    private String groupId;

    @Column(name = "source_type", nullable = false, length = 32)
    private String sourceType;

    @Column(name = "name", nullable = false, length = 64)
    private String name;

    @Column(name = "code", nullable = false, length = 64)
    private String code;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "color", length = 16)
    private String color;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "sort", nullable = false)
    private Integer sort = 0;
}
