package com.xiaoyi.scheduler.spi;

import com.xiaoyi.scheduler.enums.ChunkExecutionMode;
import com.xiaoyi.scheduler.enums.ChunkStrategy;
import com.xiaoyi.scheduler.enums.ScheduleStrategy;
import com.xiaoyi.scheduler.enums.TaskMode;

import java.time.LocalDateTime;
import java.util.List;

public interface ScheduledTaskHandler {

    /**
     * 任务编码，全局唯一
     */
    String getTaskCode();

    /**
     * 任务名称，给人看的友好名称
     */
    String getTaskName();

    /**
     * 默认 cron 表达式
     */
    String getDefaultCron();

    /**
     * 默认参数 JSON
     */
    default String getDefaultParams() {
        return "{}";
    }

    default TaskMode getTaskMode() {
        return TaskMode.SIMPLE;
    }

    default ChunkStrategy getChunkStrategy() {
        return ChunkStrategy.SINGLE;
    }

    default ChunkExecutionMode getChunkExecutionMode() {
        return ChunkExecutionMode.SEQUENTIAL;
    }

    default int getDefaultMaxChunkConcurrency() {
        return 1;
    }

    /**
     * 任务描述
     */
    String getDescription();

    /**
     * 所属模块
     */
    String getModuleName();

    default TaskPlan plan(TaskPlanContext context) throws Exception {
        PlannedChunk chunk = new PlannedChunk(
            1,
            context.taskCode() + "-single",
            context.paramsJson(),
            ScheduleStrategy.IMMEDIATE,
            null,
            LocalDateTime.now(),
            null
        );
        return new TaskPlan(List.of(chunk), null, "PLANNED", "single chunk planned");
    }

    ChunkExecutionResult executeChunk(TaskChunkContext context) throws Exception;
}
