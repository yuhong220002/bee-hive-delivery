package com.xiaoyi.scheduler.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface ScheduledTaskConfigRepository extends PageableRepository<ScheduledTaskConfig, String> {

    ScheduledTaskConfig save(ScheduledTaskConfig config);

    ScheduledTaskConfig update(ScheduledTaskConfig config);

    Optional<ScheduledTaskConfig> findByIdAndTenantId(String id, String tenantId);

    Optional<ScheduledTaskConfig> findByTenantIdAndTaskCode(String tenantId, String taskCode);

    boolean existsByTenantIdAndTaskCode(String tenantId, String taskCode);

    long countByTenantId(String tenantId);

    List<ScheduledTaskConfig> findByTenantIdAndEnabled(String tenantId, boolean enabled);

    List<ScheduledTaskConfig> findByTenantIdAndEnabledOrderByTaskCodeAsc(String tenantId, boolean enabled);

    List<ScheduledTaskConfig> findByTenantId(String tenantId);
}
