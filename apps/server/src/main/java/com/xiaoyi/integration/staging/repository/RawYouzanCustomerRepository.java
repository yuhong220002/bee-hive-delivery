package com.xiaoyi.integration.staging.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.integration.staging.entity.RawYouzanCustomer;
import com.xiaoyi.integration.staging.enums.ExternalUseridStatus;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface RawYouzanCustomerRepository extends CrudRepository<RawYouzanCustomer, String> {
    RawYouzanCustomer save(RawYouzanCustomer entity);
    RawYouzanCustomer update(RawYouzanCustomer entity);
    Optional<RawYouzanCustomer> findByIdAndTenantId(String id, String tenantId);
    List<RawYouzanCustomer> findByTenantIdAndIdIn(String tenantId, Collection<String> ids);
    Optional<RawYouzanCustomer> findByTenantIdAndSourceConfigIdAndYzOpenId(String tenantId, String sourceConfigId, String yzOpenId);
    List<RawYouzanCustomer> findByTenantIdAndSourceConfigIdAndExternalUseridStatus(String tenantId, String sourceConfigId, ExternalUseridStatus status);
}
