CREATE TABLE xy_ai_product (
    id VARCHAR(26) PRIMARY KEY,
    tenant_id VARCHAR(100) NOT NULL,
    created_time TIMESTAMP NOT NULL,
    updated_time TIMESTAMP NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    photo_url VARCHAR(1000),
    pricing_amount NUMERIC(12, 2) NOT NULL,
    price_redline_amount NUMERIC(12, 2) NOT NULL,
    product_link VARCHAR(1000) NOT NULL,
    creator_name VARCHAR(100) NOT NULL,
    trigger_keywords TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    source VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
    CONSTRAINT uk_xy_ai_product_tenant_name_link UNIQUE (tenant_id, name, product_link)
);

CREATE INDEX idx_xy_ai_product_tenant_updated_time
    ON xy_ai_product (tenant_id, updated_time DESC);

CREATE INDEX idx_xy_ai_product_tenant_status
    ON xy_ai_product (tenant_id, status);
