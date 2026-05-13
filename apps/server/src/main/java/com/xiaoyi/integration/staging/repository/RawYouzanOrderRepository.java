package com.xiaoyi.integration.staging.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.integration.staging.entity.RawYouzanOrder;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface RawYouzanOrderRepository extends CrudRepository<RawYouzanOrder, String> {
    RawYouzanOrder save(RawYouzanOrder entity);
    RawYouzanOrder update(RawYouzanOrder entity);
    Optional<RawYouzanOrder> findByIdAndTenantId(String id, String tenantId);
    List<RawYouzanOrder> findByTenantIdAndIdIn(String tenantId, Collection<String> ids);
    Optional<RawYouzanOrder> findByTenantIdAndSourceConfigIdAndTid(String tenantId, String sourceConfigId, String tid);
}
