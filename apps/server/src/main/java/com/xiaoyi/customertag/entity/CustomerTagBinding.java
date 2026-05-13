package com.xiaoyi.customertag.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "CustomerTagBinding")
@Table(
    name = "xy_customer_tag_binding",
    indexes = @Index(name = "idx_customer_tag_binding_tenant_asset", columnList = "tenant_id,asset_id"),
    uniqueConstraints = @UniqueConstraint(name = "uniq_customer_tag_binding", columnNames = {"tenant_id", "asset_id", "tag_id"})
)
@Getter
@Setter
public class CustomerTagBinding extends BaseModel {

    @Column(name = "asset_id", nullable = false, length = 64)
    private String assetId;

    @Column(name = "tag_id", nullable = false, length = 64)
    private String tagId;
}
