package com.xiaoyi.tenant.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.tenant.entity.Tenant;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface TenantRepository extends GenericRepository<Tenant, String> {
    Tenant save(Tenant tenant);

    Tenant update(Tenant tenant);

    Optional<Tenant> findByIdAndTenantId(String id, String tenantId);

    Optional<Tenant> findByTenantId(String tenantId);

    List<Tenant> findAllByTenantId(String tenantId);
}
