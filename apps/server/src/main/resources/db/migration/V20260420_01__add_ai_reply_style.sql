CREATE TABLE xy_ai_reply_style (
    id VARCHAR(26) PRIMARY KEY,
    tenant_id VARCHAR(100) NOT NULL,
    created_time TIMESTAMP NOT NULL,
    updated_time TIMESTAMP NOT NULL,
    style_code VARCHAR(64) NOT NULL,
    style_name VARCHAR(128) NOT NULL,
    style_prompt TEXT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    description VARCHAR(512),
    CONSTRAINT uniq_ai_reply_style_tenant_code UNIQUE (tenant_id, style_code)
);

CREATE INDEX idx_ai_reply_style_status
    ON xy_ai_reply_style (status);

ALTER TABLE xy_ai_agent
    ADD COLUMN reply_style_id VARCHAR(26);

CREATE INDEX idx_ai_agent_reply_style_id
    ON xy_ai_agent (reply_style_id);
