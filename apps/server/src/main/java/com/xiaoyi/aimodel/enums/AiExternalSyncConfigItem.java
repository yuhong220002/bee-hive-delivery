package com.xiaoyi.aimodel.enums;

public enum AiExternalSyncConfigItem {
    LAST_EXECUTED_AT(
        "external_sync_last_executed_at",
        "模型元数据同步最近执行时间",
        "",
        "Models.dev 同步最近一次执行时间（ISO8601）"
    ),
    LAST_ETAG(
        "external_sync_last_etag",
        "模型元数据同步最近ETag",
        "",
        "Models.dev 最近响应 ETag"
    ),
    LAST_STATUS(
        "external_sync_last_status",
        "模型元数据同步最近状态",
        "",
        "最近一次同步状态：SUCCESS/FAILED/NO_UPDATE"
    ),
    EXECUTION_LOCK(
        "external_sync_execution_lock",
        "模型元数据同步执行锁",
        "IDLE",
        "并发执行锁，IDLE 或 RUNNING:<syncId>"
    );

    public static final String MODULE_CODE = "aimodel";
    public static final String MODULE_NAME = "AI模型配置";

    private final String configCode;
    private final String configName;
    private final String defaultValue;
    private final String description;

    AiExternalSyncConfigItem(String configCode, String configName, String defaultValue, String description) {
        this.configCode = configCode;
        this.configName = configName;
        this.defaultValue = defaultValue;
        this.description = description;
    }

    public String getConfigCode() {
        return configCode;
    }

    public String getConfigName() {
        return configName;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public String getDescription() {
        return description;
    }
}
