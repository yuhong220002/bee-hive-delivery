package com.xiaoyi.integration.fusion.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "CustomerAssetSourceMapping")
@Table(
    name = "xy_customer_asset_source_mapping",
    indexes = @Index(name = "idx_customer_asset_source_mapping_tenant_asset", columnList = "tenant_id,asset_id"),
    uniqueConstraints = @UniqueConstraint(name = "uniq_customer_asset_source_mapping", columnNames = {"tenant_id", "source_type", "source_config_id", "source_user_id"})
)
@Getter
@Setter
public class CustomerAssetSourceMapping extends BaseModel {
    @Column(name = "source_type", nullable = false, length = 32)
    private String sourceType;

    @Column(name = "source_config_id", nullable = false, length = 26)
    private String sourceConfigId;

    @Column(name = "source_user_id", nullable = false, length = 128)
    private String sourceUserId;

    @Column(name = "asset_id", nullable = false, length = 26)
    private String assetId;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "ACTIVE";
}
