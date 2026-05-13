package com.xiaoyi.scheduler.entity;

import com.xiaoyi.common.model.BaseModel;
import com.xiaoyi.scheduler.enums.ScheduleStrategy;
import com.xiaoyi.scheduler.enums.TaskChunkStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "xy_scheduled_task_chunk",
    uniqueConstraints = @UniqueConstraint(name = "uniq_task_chunk_run_no", columnNames = {"run_id", "chunk_no"}),
    indexes = {
        @Index(name = "idx_task_chunk_run_status_time", columnList = "run_id,status,scheduled_at"),
        @Index(name = "idx_task_chunk_tenant_status_time", columnList = "tenant_id,status,scheduled_at")
    }
)
@Getter
@Setter
public class ScheduledTaskChunk extends BaseModel {

    @Column(name = "run_id", nullable = false, length = 64)
    private String runId;

    @Column(name = "chunk_no", nullable = false)
    private int chunkNo;

    @Column(name = "chunk_key", length = 128)
    private String chunkKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private TaskChunkStatus status = TaskChunkStatus.PENDING;

    @Column(name = "chunk_type", nullable = false, length = 32)
    private String chunkType;

    @Column(name = "params_json", columnDefinition = "text")
    private String paramsJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "schedule_strategy", nullable = false, length = 32)
    private ScheduleStrategy scheduleStrategy = ScheduleStrategy.IMMEDIATE;

    @Column(name = "schedule_params_json", columnDefinition = "text")
    private String scheduleParamsJson;

    @Column(name = "scheduled_at", nullable = false)
    private LocalDateTime scheduledAt;

    @Column(name = "record_count")
    private Long recordCount;

    @Column(name = "processed_count", nullable = false)
    private long processedCount = 0;

    @Column(name = "success_count", nullable = false)
    private long successCount = 0;

    @Column(name = "failed_count", nullable = false)
    private long failedCount = 0;

    @Column(name = "skipped_count", nullable = false)
    private long skippedCount = 0;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "max_retry_count", nullable = false)
    private int maxRetryCount = 1;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "heartbeat_at")
    private LocalDateTime heartbeatAt;
}
