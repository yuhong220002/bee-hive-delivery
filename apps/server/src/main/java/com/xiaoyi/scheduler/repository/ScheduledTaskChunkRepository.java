package com.xiaoyi.scheduler.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.scheduler.entity.ScheduledTaskChunk;
import com.xiaoyi.scheduler.enums.TaskChunkStatus;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@TenantFiltering
public interface ScheduledTaskChunkRepository extends PageableRepository<ScheduledTaskChunk, String> {

    ScheduledTaskChunk save(ScheduledTaskChunk chunk);

    ScheduledTaskChunk update(ScheduledTaskChunk chunk);

    List<ScheduledTaskChunk> findByTenantIdAndRunIdOrderByChunkNoAsc(String tenantId, String runId);

    List<ScheduledTaskChunk> findByTenantIdAndRunIdAndStatusOrderByChunkNoAsc(String tenantId, String runId, TaskChunkStatus status);

    List<ScheduledTaskChunk> findByTenantIdAndRunIdAndStatusAndScheduledAtLessThanEqualsOrderByChunkNoAsc(
        String tenantId,
        String runId,
        TaskChunkStatus status,
        LocalDateTime scheduledAt
    );

    long countByTenantIdAndStatus(String tenantId, TaskChunkStatus status);

    long deleteByTenantIdAndCreatedTimeBefore(String tenantId, LocalDateTime beforeTime);
}
