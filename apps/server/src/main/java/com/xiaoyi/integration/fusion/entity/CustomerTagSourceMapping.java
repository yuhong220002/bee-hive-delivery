package com.xiaoyi.integration.fusion.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "CustomerTagSourceMapping")
@Table(
    name = "xy_customer_tag_source_mapping",
    indexes = @Index(name = "idx_customer_tag_source_mapping_tenant_tag", columnList = "tenant_id,tag_id"),
    uniqueConstraints = @UniqueConstraint(name = "uniq_customer_tag_source_mapping", columnNames = {"tenant_id", "source_type", "source_config_id", "source_tag_id"})
)
@Getter
@Setter
public class CustomerTagSourceMapping extends BaseModel {
    @Column(name = "source_type", nullable = false, length = 32)
    private String sourceType;

    @Column(name = "source_config_id", nullable = false, length = 26)
    private String sourceConfigId;

    @Column(name = "source_tag_id", nullable = false, length = 128)
    private String sourceTagId;

    @Column(name = "tag_id", nullable = false, length = 26)
    private String tagId;
}
