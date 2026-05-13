CREATE TABLE xy_product_image_asset (
    id VARCHAR(26) PRIMARY KEY,
    tenant_id VARCHAR(100) NOT NULL,
    created_time TIMESTAMP NOT NULL,
    updated_time TIMESTAMP NOT NULL,
    biz_type VARCHAR(50) NOT NULL,
    bucket VARCHAR(100) NOT NULL,
    region VARCHAR(50) NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    etag VARCHAR(128),
    access_url VARCHAR(1000) NOT NULL,
    status VARCHAR(30) NOT NULL,
    bound_product_id VARCHAR(26),
    uploaded_by VARCHAR(100) NOT NULL,
    delete_failed_reason VARCHAR(1000),
    delete_failed_time TIMESTAMP,
    CONSTRAINT uk_xy_product_image_asset_tenant_object_key UNIQUE (tenant_id, object_key)
);

CREATE INDEX idx_xy_product_image_asset_tenant_status
    ON xy_product_image_asset (tenant_id, status);

CREATE INDEX idx_xy_product_image_asset_tenant_bound_product
    ON xy_product_image_asset (tenant_id, bound_product_id);
