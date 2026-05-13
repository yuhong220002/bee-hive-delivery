package com.xiaoyi.customerorder.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity(name = "CustomerOrder")
@Table(
    name = "xy_customer_order",
    indexes = @Index(name = "idx_customer_order_tenant_asset", columnList = "tenant_id,asset_id"),
    uniqueConstraints = @UniqueConstraint(name = "uniq_customer_order_source", columnNames = {"tenant_id", "source_type", "source_config_id", "source_order_id"})
)
@Getter
@Setter
public class CustomerOrder extends BaseModel {
    @Column(name = "asset_id", nullable = false, length = 26)
    private String assetId;

    @Column(name = "source_type", nullable = false, length = 32)
    private String sourceType;

    @Column(name = "source_config_id", nullable = false, length = 26)
    private String sourceConfigId;

    @Column(name = "source_order_id", nullable = false, length = 128)
    private String sourceOrderId;

    @Column(name = "order_status", nullable = false, length = 32)
    private String orderStatus;

    @Column(name = "total_amount", precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "pay_time")
    private LocalDateTime payTime;

    @Column(name = "payload_json", columnDefinition = "TEXT")
    private String payloadJson;
}
