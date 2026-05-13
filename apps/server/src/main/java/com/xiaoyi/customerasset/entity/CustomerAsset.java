package com.xiaoyi.customerasset.entity;

import com.xiaoyi.common.model.BaseModel;
import com.xiaoyi.customerasset.enums.CustomerAssetStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "CustomerAsset")
@Table(
    name = "xy_customer_asset",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_customer_asset_tenant_mobile", columnNames = {"tenant_id", "mobile"}),
        @UniqueConstraint(name = "uniq_customer_asset_tenant_email", columnNames = {"tenant_id", "email"})
    }
)
@Getter
@Setter
public class CustomerAsset extends BaseModel {

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Column(name = "mobile", length = 32)
    private String mobile;

    @Column(name = "email", length = 128)
    private String email;

    @Column(name = "avatar", length = 512)
    private String avatar;

    @Column(name = "gender")
    private Integer gender;

    @Column(name = "company", length = 256)
    private String company;

    @Column(name = "remark", length = 512)
    private String remark;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private CustomerAssetStatus status = CustomerAssetStatus.ENABLED;
}
