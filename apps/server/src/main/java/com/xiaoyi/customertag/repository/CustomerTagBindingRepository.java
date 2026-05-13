package com.xiaoyi.customertag.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.customertag.entity.CustomerTagBinding;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface CustomerTagBindingRepository extends CrudRepository<CustomerTagBinding, String> {
    CustomerTagBinding save(CustomerTagBinding binding);
    void delete(CustomerTagBinding binding);
    Optional<CustomerTagBinding> findByTenantIdAndAssetIdAndTagId(String tenantId, String assetId, String tagId);
    List<CustomerTagBinding> findByTenantIdAndAssetId(String tenantId, String assetId);
}
