-- Seed SMS PlatformConfig placeholders for the system tenant only.
-- These values are placeholders and must be filled in manually by an administrator.

INSERT INTO xy_platform_config (
    id,
    tenant_id,
    created_time,
    updated_time,
    module_code,
    module_name,
    config_code,
    config_name,
    config_value,
    description
)
SELECT md5('system:SMS:' || 'SMS_SECRET_ID'), 'system', NOW(), NOW(), 'SMS', '短信配置', 'SMS_SECRET_ID', '短信 SecretId', '', '腾讯云短信 SecretId 占位配置，待管理员补充'
WHERE NOT EXISTS (
    SELECT 1 FROM xy_platform_config pc
    WHERE pc.tenant_id = 'system'
      AND pc.module_code = 'SMS'
      AND pc.config_code = 'SMS_SECRET_ID'
);

INSERT INTO xy_platform_config (
    id,
    tenant_id,
    created_time,
    updated_time,
    module_code,
    module_name,
    config_code,
    config_name,
    config_value,
    description
)
SELECT md5('system:SMS:' || 'SMS_SECRET_KEY'), 'system', NOW(), NOW(), 'SMS', '短信配置', 'SMS_SECRET_KEY', '短信 SecretKey', '', '腾讯云短信 SecretKey 占位配置，待管理员补充'
WHERE NOT EXISTS (
    SELECT 1 FROM xy_platform_config pc
    WHERE pc.tenant_id = 'system'
      AND pc.module_code = 'SMS'
      AND pc.config_code = 'SMS_SECRET_KEY'
);

INSERT INTO xy_platform_config (
    id,
    tenant_id,
    created_time,
    updated_time,
    module_code,
    module_name,
    config_code,
    config_name,
    config_value,
    description
)
SELECT md5('system:SMS:' || 'SMS_SDK_APP_ID'), 'system', NOW(), NOW(), 'SMS', '短信配置', 'SMS_SDK_APP_ID', '短信 SDK AppId', '', '腾讯云短信 SDK AppId 占位配置，待管理员补充'
WHERE NOT EXISTS (
    SELECT 1 FROM xy_platform_config pc
    WHERE pc.tenant_id = 'system'
      AND pc.module_code = 'SMS'
      AND pc.config_code = 'SMS_SDK_APP_ID'
);

INSERT INTO xy_platform_config (
    id,
    tenant_id,
    created_time,
    updated_time,
    module_code,
    module_name,
    config_code,
    config_name,
    config_value,
    description
)
SELECT md5('system:SMS:' || 'SMS_SIGN_NAME'), 'system', NOW(), NOW(), 'SMS', '短信配置', 'SMS_SIGN_NAME', '短信签名', '', '腾讯云短信签名占位配置，待管理员补充'
WHERE NOT EXISTS (
    SELECT 1 FROM xy_platform_config pc
    WHERE pc.tenant_id = 'system'
      AND pc.module_code = 'SMS'
      AND pc.config_code = 'SMS_SIGN_NAME'
);

INSERT INTO xy_platform_config (
    id,
    tenant_id,
    created_time,
    updated_time,
    module_code,
    module_name,
    config_code,
    config_name,
    config_value,
    description
)
SELECT md5('system:SMS:' || 'SMS_TEMPLATE_ID'), 'system', NOW(), NOW(), 'SMS', '短信配置', 'SMS_TEMPLATE_ID', '短信模板 ID', '', '腾讯云短信模板 ID 占位配置，待管理员补充'
WHERE NOT EXISTS (
    SELECT 1 FROM xy_platform_config pc
    WHERE pc.tenant_id = 'system'
      AND pc.module_code = 'SMS'
      AND pc.config_code = 'SMS_TEMPLATE_ID'
);

INSERT INTO xy_platform_config (
    id,
    tenant_id,
    created_time,
    updated_time,
    module_code,
    module_name,
    config_code,
    config_name,
    config_value,
    description
)
SELECT md5('system:SMS:' || 'SMS_REGION'), 'system', NOW(), NOW(), 'SMS', '短信配置', 'SMS_REGION', '短信区域', 'ap-guangzhou', '腾讯云短信区域，默认 ap-guangzhou'
WHERE NOT EXISTS (
    SELECT 1 FROM xy_platform_config pc
    WHERE pc.tenant_id = 'system'
      AND pc.module_code = 'SMS'
      AND pc.config_code = 'SMS_REGION'
);
