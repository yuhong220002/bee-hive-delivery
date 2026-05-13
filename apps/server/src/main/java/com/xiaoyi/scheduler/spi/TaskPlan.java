package com.xiaoyi.scheduler.spi;

import java.util.List;

public record TaskPlan(
    List<PlannedChunk> chunks,
    Long totalRecordCount,
    String progressStage,
    String progressMessage
) {
}
