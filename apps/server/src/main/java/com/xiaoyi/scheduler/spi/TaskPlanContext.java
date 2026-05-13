package com.xiaoyi.scheduler.spi;

import com.xiaoyi.scheduler.enums.TaskTriggerType;

import java.time.LocalDateTime;

public record TaskPlanContext(
    String tenantId,
    String runId,
    String taskCode,
    String paramsJson,
    TaskTriggerType triggerType,
    LocalDateTime plannedAt
) {
}
