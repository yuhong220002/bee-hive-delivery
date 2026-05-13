package com.xiaoyi.asset.entity;

import com.xiaoyi.asset.enums.ProductImageAssetStatus;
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

import java.time.LocalDateTime;

@Entity(name = "ProductImageAsset")
@Table(
    name = "xy_product_image_asset",
    indexes = {
        @Index(name = "idx_xy_product_image_asset_tenant_status", columnList = "tenant_id,status"),
        @Index(name = "idx_xy_product_image_asset_tenant_bound_product", columnList = "tenant_id,bound_product_id")
    },
    uniqueConstraints = @UniqueConstraint(
        name = "uk_xy_product_image_asset_tenant_object_key",
        columnNames = {"tenant_id", "object_key"}
    )
)
@Getter
@Setter
public class ProductImageAsset extends BaseModel {

    @Column(name = "biz_type", nullable = false, length = 50)
    private String bizType;

    @Column(name = "bucket", nullable = false, length = 100)
    private String bucket;

    @Column(name = "region", nullable = false, length = 50)
    private String region;

    @Column(name = "object_key", nullable = false, length = 500)
    private String objectKey;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "mime_type", nullable = false, length = 100)
    private String mimeType;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Column(name = "etag", length = 128)
    private String etag;

    @Column(name = "access_url", nullable = false, length = 1000)
    private String accessUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ProductImageAssetStatus status;

    @Column(name = "bound_product_id", length = 26)
    private String boundProductId;

    @Column(name = "uploaded_by", nullable = false, length = 100)
    private String uploadedBy;

    @Column(name = "delete_failed_reason", length = 1000)
    private String deleteFailedReason;

    @Column(name = "delete_failed_time")
    private LocalDateTime deleteFailedTime;
}
