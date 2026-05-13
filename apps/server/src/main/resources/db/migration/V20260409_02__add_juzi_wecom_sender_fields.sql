ALTER TABLE IF EXISTS public.xy_juzi_wecom_account_binding
    ADD COLUMN IF NOT EXISTS bot_wx_id VARCHAR(128),
    ADD COLUMN IF NOT EXISTS wecom_user_id VARCHAR(128),
    ADD COLUMN IF NOT EXISTS bot_nick_name VARCHAR(255);
