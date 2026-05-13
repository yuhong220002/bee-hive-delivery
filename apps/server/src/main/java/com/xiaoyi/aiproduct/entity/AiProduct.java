package com.xiaoyi.aiproduct.entity;

import com.xiaoyi.aiproduct.enums.AiProductSource;
import com.xiaoyi.aiproduct.enums.AiProductStatus;
import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity(name = "AiProduct")
@Table(
    name = "xy_ai_product",
    indexes = {
        @Index(name = "idx_xy_ai_product_tenant_updated_time", columnList = "tenant_id,updated_time"),
        @Index(name = "idx_xy_ai_product_tenant_status", columnList = "tenant_id,status")
    },
    uniqueConstraints = @UniqueConstraint(
        name = "uk_xy_ai_product_tenant_name_link",
        columnNames = {"tenant_id", "name", "product_link"}
    )
)
@Getter
@Setter
public class AiProduct extends BaseModel {

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @Column(name = "photo_url", length = 1000)
    private String photoUrl;

    @Column(name = "photo_asset_id", length = 26)
    private String photoAssetId;

    @Column(name = "pricing_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal pricingAmount;

    @Column(name = "price_redline_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal priceRedlineAmount;

    @Column(name = "product_link", nullable = false, length = 1000)
    private String productLink;

    @Column(name = "creator_name", nullable = false, length = 100)
    private String creatorName;

    @Column(name = "trigger_keywords", columnDefinition = "TEXT")
    private String triggerKeywords;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AiProductStatus status = AiProductStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 30)
    private AiProductSource source = AiProductSource.MANUAL;
}
