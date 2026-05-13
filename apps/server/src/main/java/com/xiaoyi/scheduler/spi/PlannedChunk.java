package com.xiaoyi.scheduler.spi;

import com.xiaoyi.scheduler.enums.ScheduleStrategy;

import java.time.LocalDateTime;

public record PlannedChunk(
    int chunkNo,
    String chunkKey,
    String paramsJson,
    ScheduleStrategy scheduleStrategy,
    String scheduleParamsJson,
    LocalDateTime scheduledAt,
    Long recordCount
) {
}
