package com.xiaoyi.scheduler.enums;

import lombok.Getter;

/**
 * 调度器平台配置项枚举。
 * 定义调度器模块在 xy_platform_config 表中的配置项元数据。
 */
@Getter
public enum SchedulerConfigItem {

    MAX_GLOBAL_CHUNK_CONCURRENCY(
        "max_global_chunk_concurrency",
        "全局 chunk 并发上限",
        "10",
        "系统级最大并发 chunk 数"
    ),
    DEFAULT_TASK_CHUNK_CONCURRENCY(
        "default_task_chunk_concurrency",
        "默认任务 chunk 并发上限",
        "1",
        "任务未配置并发度时的默认 chunk 并发上限"
    ),
    RUN_INTERRUPT_TIMEOUT_MINUTES(
        "run_interrupt_timeout_minutes",
        "运行中断判定时间",
        "10",
        "RUNNING/STOPPING 运行超过阈值无心跳时判定为 INTERRUPTED（分钟）"
    ),
    HISTORY_RETENTION_DAYS(
        "history_retention_days",
        "历史记录保留天数",
        "30",
        "执行历史保留天数"
    );

    public static final String MODULE_CODE = "scheduler";
    public static final String MODULE_NAME = "任务调度";

    private final String configCode;
    private final String configName;
    private final String defaultValue;
    private final String description;

    SchedulerConfigItem(String configCode, String configName, String defaultValue, String description) {
        this.configCode = configCode;
        this.configName = configName;
        this.defaultValue = defaultValue;
        this.description = description;
    }

    public int getDefaultValueAsInt() {
        return Integer.parseInt(defaultValue);
    }

    public long getDefaultValueAsLong() {
        return Long.parseLong(defaultValue);
    }
}
