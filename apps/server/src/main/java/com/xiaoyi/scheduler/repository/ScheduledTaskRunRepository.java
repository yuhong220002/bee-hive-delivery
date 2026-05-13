package com.xiaoyi.scheduler.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.enums.TaskRunStatus;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.repository.PageableRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface ScheduledTaskRunRepository extends PageableRepository<ScheduledTaskRun, String> {

    ScheduledTaskRun save(ScheduledTaskRun run);

    ScheduledTaskRun update(ScheduledTaskRun run);

    Optional<ScheduledTaskRun> findByIdAndTenantId(String id, String tenantId);

    Page<ScheduledTaskRun> findByTenantIdAndTaskCodeOrderByCreatedTimeDesc(String tenantId, String taskCode, Pageable pageable);

    List<ScheduledTaskRun> findByTenantIdAndStatusOrderByCreatedTimeAsc(String tenantId, TaskRunStatus status);

    List<ScheduledTaskRun> findByTenantIdAndStatusInOrderByCreatedTimeAsc(String tenantId, List<TaskRunStatus> statuses);

    boolean existsByTenantIdAndTaskCodeAndStatusIn(String tenantId, String taskCode, List<TaskRunStatus> statuses);

    long deleteByTenantIdAndCreatedTimeBefore(String tenantId, LocalDateTime beforeTime);
}
