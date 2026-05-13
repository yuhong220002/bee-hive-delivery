package com.xiaoyi.scheduler.entity;

import com.xiaoyi.common.model.BaseModel;
import com.xiaoyi.scheduler.enums.TaskControlAction;
import com.xiaoyi.scheduler.enums.TaskRunStatus;
import com.xiaoyi.scheduler.enums.TaskTriggerType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "xy_scheduled_task_run",
    indexes = {
        @Index(name = "idx_task_run_tenant_code_created", columnList = "tenant_id,task_code,created_time"),
        @Index(name = "idx_task_run_tenant_status_created", columnList = "tenant_id,status,created_time")
    }
)
@Getter
@Setter
public class ScheduledTaskRun extends BaseModel {

    @Column(name = "task_config_id", nullable = false, length = 64)
    private String taskConfigId;

    @Column(name = "task_code", nullable = false, length = 64)
    private String taskCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false, length = 16)
    private TaskTriggerType triggerType = TaskTriggerType.SCHEDULED;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private TaskRunStatus status = TaskRunStatus.PENDING;

    @Column(name = "params_json", columnDefinition = "text")
    private String paramsJson;

    @Column(name = "total_chunk_count", nullable = false)
    private int totalChunkCount = 0;

    @Column(name = "pending_chunk_count", nullable = false)
    private int pendingChunkCount = 0;

    @Column(name = "running_chunk_count", nullable = false)
    private int runningChunkCount = 0;

    @Column(name = "success_chunk_count", nullable = false)
    private int successChunkCount = 0;

    @Column(name = "failed_chunk_count", nullable = false)
    private int failedChunkCount = 0;

    @Column(name = "total_record_count")
    private Long totalRecordCount;

    @Column(name = "processed_record_count", nullable = false)
    private long processedRecordCount = 0;

    @Column(name = "success_record_count", nullable = false)
    private long successRecordCount = 0;

    @Column(name = "failed_record_count", nullable = false)
    private long failedRecordCount = 0;

    @Column(name = "skipped_record_count", nullable = false)
    private long skippedRecordCount = 0;

    @Column(name = "progress_stage", length = 64)
    private String progressStage;

    @Column(name = "progress_message", length = 512)
    private String progressMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "control_requested", nullable = false, length = 32)
    private TaskControlAction controlRequested = TaskControlAction.NONE;

    @Column(name = "last_error_message", columnDefinition = "text")
    private String lastErrorMessage;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "heartbeat_at")
    private LocalDateTime heartbeatAt;
}
