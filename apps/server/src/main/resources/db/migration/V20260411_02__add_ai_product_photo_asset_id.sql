ALTER TABLE xy_ai_product
    ADD COLUMN photo_asset_id VARCHAR(26);

CREATE INDEX idx_xy_ai_product_tenant_photo_asset
    ON xy_ai_product (tenant_id, photo_asset_id);
