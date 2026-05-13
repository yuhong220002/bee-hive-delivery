package com.xiaoyi.scheduler.entity;

import com.xiaoyi.common.model.BaseModel;
import com.xiaoyi.scheduler.enums.ChunkExecutionMode;
import com.xiaoyi.scheduler.enums.ChunkStrategy;
import com.xiaoyi.scheduler.enums.TaskMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
    name = "xy_scheduled_task_config",
    uniqueConstraints = @UniqueConstraint(name = "uniq_task_config_tenant_code", columnNames = {"tenant_id", "task_code"})
)
@Getter
@Setter
public class ScheduledTaskConfig extends BaseModel {

    @Column(name = "task_name", nullable = false, length = 128)
    private String taskName;

    @Column(name = "task_code", nullable = false, length = 64)
    private String taskCode;

    @Column(name = "description", length = 512)
    private String description;

    @Column(name = "cron_expression", nullable = false, length = 64)
    private String cronExpression;

    @Column(name = "default_params_json", columnDefinition = "text")
    private String defaultParamsJson;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "module_name", nullable = false, length = 64)
    private String moduleName;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_mode", nullable = false, length = 16)
    private TaskMode taskMode = TaskMode.SIMPLE;

    @Enumerated(EnumType.STRING)
    @Column(name = "chunk_strategy", nullable = false, length = 32)
    private ChunkStrategy chunkStrategy = ChunkStrategy.SINGLE;

    @Enumerated(EnumType.STRING)
    @Column(name = "chunk_execution_mode", nullable = false, length = 16)
    private ChunkExecutionMode chunkExecutionMode = ChunkExecutionMode.SEQUENTIAL;

    @Column(name = "max_chunk_concurrency", nullable = false)
    private int maxChunkConcurrency = 1;

    @Column(name = "allow_overlap", nullable = false)
    private boolean allowOverlap = false;

    @Column(name = "allow_manual_trigger", nullable = false)
    private boolean allowManualTrigger = true;
}
