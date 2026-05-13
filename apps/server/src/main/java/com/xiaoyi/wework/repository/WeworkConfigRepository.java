package com.xiaoyi.wework.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.wework.entity.WeworkConfig;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface WeworkConfigRepository extends CrudRepository<WeworkConfig, String> {
    Optional<WeworkConfig> findByIdAndTenantId(String id, String tenantId);

    Optional<WeworkConfig> findByTenantId(String tenantId);

    Optional<WeworkConfig> findByTenantIdAndEnabledTrue(String tenantId);
}
