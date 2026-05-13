package com.xiaoyi.customertag.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.customertag.entity.CustomerTagHistory;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.repository.PageableRepository;

@Repository
@TenantFiltering
public interface CustomerTagHistoryRepository extends PageableRepository<CustomerTagHistory, String> {
    CustomerTagHistory save(CustomerTagHistory history);
    Page<CustomerTagHistory> findByTenantIdAndAssetIdOrderByCreatedTimeDesc(String tenantId, String assetId, Pageable pageable);
}
