package com.xiaoyi.integration.fusion.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.integration.fusion.entity.CustomerTagSourceMapping;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface CustomerTagSourceMappingRepository extends CrudRepository<CustomerTagSourceMapping, String> {
    CustomerTagSourceMapping save(CustomerTagSourceMapping entity);
    CustomerTagSourceMapping update(CustomerTagSourceMapping entity);
    Optional<CustomerTagSourceMapping> findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceTagId(
        String tenantId,
        String sourceType,
        String sourceConfigId,
        String sourceTagId
    );
}
