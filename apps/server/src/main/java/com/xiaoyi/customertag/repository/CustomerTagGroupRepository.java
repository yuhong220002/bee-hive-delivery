package com.xiaoyi.customertag.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.customertag.entity.CustomerTagGroup;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.repository.PageableRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface CustomerTagGroupRepository extends PageableRepository<CustomerTagGroup, String> {
    CustomerTagGroup save(CustomerTagGroup group);
    CustomerTagGroup update(CustomerTagGroup group);
    Optional<CustomerTagGroup> findByIdAndTenantId(String id, String tenantId);
    Optional<CustomerTagGroup> findByTenantIdAndCode(String tenantId, String code);
    boolean existsByTenantIdAndCode(String tenantId, String code);
    Page<CustomerTagGroup> findByTenantId(String tenantId, Pageable pageable);
    Page<CustomerTagGroup> findByTenantIdAndEnabled(String tenantId, boolean enabled, Pageable pageable);
}
