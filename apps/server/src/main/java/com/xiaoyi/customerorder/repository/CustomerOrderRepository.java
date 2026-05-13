package com.xiaoyi.customerorder.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.customerorder.entity.CustomerOrder;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface CustomerOrderRepository extends CrudRepository<CustomerOrder, String> {
    CustomerOrder save(CustomerOrder entity);
    CustomerOrder update(CustomerOrder entity);
    Optional<CustomerOrder> findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceOrderId(String tenantId, String sourceType, String sourceConfigId, String sourceOrderId);
    List<CustomerOrder> findByTenantIdAndAssetId(String tenantId, String assetId);
}
