package com.xiaoyi.integration.fusion.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.integration.fusion.entity.CustomerAssetSourceMapping;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface CustomerAssetSourceMappingRepository extends CrudRepository<CustomerAssetSourceMapping, String> {
    CustomerAssetSourceMapping save(CustomerAssetSourceMapping entity);
    CustomerAssetSourceMapping update(CustomerAssetSourceMapping entity);
    Optional<CustomerAssetSourceMapping> findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceUserId(
        String tenantId,
        String sourceType,
        String sourceConfigId,
        String sourceUserId
    );
    Optional<CustomerAssetSourceMapping> findByTenantIdAndSourceTypeAndSourceUserId(String tenantId, String sourceType, String sourceUserId);
}
