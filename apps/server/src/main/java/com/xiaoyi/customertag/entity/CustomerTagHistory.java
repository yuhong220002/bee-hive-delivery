package com.xiaoyi.customertag.entity;

import com.xiaoyi.common.model.BaseModel;
import com.xiaoyi.customertag.enums.CustomerTagHistoryOperation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "CustomerTagHistory")
@Table(
    name = "xy_customer_tag_history",
    indexes = {
        @Index(name = "idx_customer_tag_history_tenant_asset_time", columnList = "tenant_id,asset_id,created_time"),
        @Index(name = "idx_customer_tag_history_tenant_tag_time", columnList = "tenant_id,tag_id,created_time")
    }
)
@Getter
@Setter
public class CustomerTagHistory extends BaseModel {

    @Column(name = "asset_id", nullable = false, length = 64)
    private String assetId;

    @Column(name = "tag_id", nullable = false, length = 64)
    private String tagId;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation", nullable = false, length = 16)
    private CustomerTagHistoryOperation operation;

    @Column(name = "actor_id", nullable = false, length = 64)
    private String actorId;

    @Column(name = "reason", length = 255)
    private String reason;
}
