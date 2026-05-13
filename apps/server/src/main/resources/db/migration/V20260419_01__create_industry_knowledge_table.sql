CREATE TABLE xy_industry_knowledge (
    id VARCHAR(26) PRIMARY KEY,
    tenant_id VARCHAR(100) NOT NULL,
    created_time TIMESTAMP NOT NULL,
    updated_time TIMESTAMP NOT NULL,
    question VARCHAR(500) NOT NULL,
    answer TEXT NOT NULL
);

CREATE INDEX idx_xy_industry_knowledge_tenant_updated_time
    ON xy_industry_knowledge (tenant_id, updated_time DESC);
