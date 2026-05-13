package com.xiaoyi.customerasset.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.customerasset.entity.CustomerAsset;
import com.xiaoyi.customerasset.enums.CustomerAssetStatus;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.repository.PageableRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface CustomerAssetRepository extends PageableRepository<CustomerAsset, String> {
    CustomerAsset save(CustomerAsset customerAsset);

    CustomerAsset update(CustomerAsset customerAsset);

    Optional<CustomerAsset> findByIdAndTenantId(String id, String tenantId);

    Optional<CustomerAsset> findByTenantIdAndMobile(String tenantId, String mobile);

    Optional<CustomerAsset> findByTenantIdAndEmail(String tenantId, String email);

    @Query(
        value = """
            SELECT ua FROM CustomerAsset ua
            WHERE ua.tenantId = :tenantId
              AND (:status IS NULL OR ua.status = :status)
              AND (:mobile IS NULL OR ua.mobile = :mobile)
              AND (:email IS NULL OR ua.email = :email)
              AND (:includeDeleted = true OR ua.status <> :deletedStatus)
            """,
        countQuery = """
            SELECT COUNT(ua) FROM CustomerAsset ua
            WHERE ua.tenantId = :tenantId
              AND (:status IS NULL OR ua.status = :status)
              AND (:mobile IS NULL OR ua.mobile = :mobile)
              AND (:email IS NULL OR ua.email = :email)
              AND (:includeDeleted = true OR ua.status <> :deletedStatus)
            """
    )
    Page<CustomerAsset> search(
        String tenantId,
        CustomerAssetStatus status,
        String mobile,
        String email,
        boolean includeDeleted,
        CustomerAssetStatus deletedStatus,
        Pageable pageable
    );
}
