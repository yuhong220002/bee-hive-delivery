package com.xiaoyi.asset.repository;

import com.xiaoyi.asset.entity.ProductImageAsset;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface ProductImageAssetRepository extends PageableRepository<ProductImageAsset, String> {

    ProductImageAsset save(ProductImageAsset asset);

    ProductImageAsset update(ProductImageAsset asset);

    Optional<ProductImageAsset> findByIdAndTenantId(String id, String tenantId);

    Optional<ProductImageAsset> findByTenantIdAndObjectKey(String tenantId, String objectKey);

    boolean existsByTenantIdAndObjectKey(String tenantId, String objectKey);

    List<ProductImageAsset> findByTenantIdAndBoundProductId(String tenantId, String boundProductId);
}
