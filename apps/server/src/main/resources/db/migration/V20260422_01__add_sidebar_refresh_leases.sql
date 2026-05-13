ALTER TABLE IF EXISTS xy_inbox_sidebar_snapshot
    ADD COLUMN IF NOT EXISTS insight_refresh_owner VARCHAR(80);

ALTER TABLE IF EXISTS xy_inbox_sidebar_snapshot
    ADD COLUMN IF NOT EXISTS insight_refresh_lease_until BIGINT;

ALTER TABLE IF EXISTS xy_inbox_sidebar_snapshot
    ADD COLUMN IF NOT EXISTS suggestion_refresh_owner VARCHAR(80);

ALTER TABLE IF EXISTS xy_inbox_sidebar_snapshot
    ADD COLUMN IF NOT EXISTS suggestion_refresh_lease_until BIGINT;
