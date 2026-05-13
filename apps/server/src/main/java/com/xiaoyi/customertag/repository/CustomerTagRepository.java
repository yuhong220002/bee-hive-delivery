package com.xiaoyi.customertag.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.customertag.entity.CustomerTag;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.repository.PageableRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface CustomerTagRepository extends PageableRepository<CustomerTag, String> {
    CustomerTag save(CustomerTag tag);
    CustomerTag update(CustomerTag tag);
    Optional<CustomerTag> findByIdAndTenantId(String id, String tenantId);
    boolean existsByTenantIdAndSourceTypeAndCode(String tenantId, String sourceType, String code);
    List<CustomerTag> findByTenantIdAndIdIn(String tenantId, Collection<String> tagIds);
    Optional<CustomerTag> findByTenantIdAndSourceTypeAndCode(String tenantId, String sourceType, String code);

    @Query(
        value = """
            SELECT t FROM CustomerTag t
            WHERE t.tenantId = :tenantId
              AND (:groupId IS NULL OR t.groupId = :groupId)
              AND (:enabled IS NULL OR t.enabled = :enabled)
            """,
        countQuery = """
            SELECT COUNT(t) FROM CustomerTag t
            WHERE t.tenantId = :tenantId
              AND (:groupId IS NULL OR t.groupId = :groupId)
              AND (:enabled IS NULL OR t.enabled = :enabled)
            """
    )
    Page<CustomerTag> search(String tenantId, String groupId, Boolean enabled, Pageable pageable);
}
