package com.xiaoyi.aiproduct.repository;

import com.xiaoyi.aiproduct.entity.AiProduct;
import com.xiaoyi.aiproduct.enums.AiProductStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AiProductRepository extends PageableRepository<AiProduct, String> {
    AiProduct save(AiProduct product);
    AiProduct update(AiProduct product);
    Optional<AiProduct> findByIdAndTenantId(String id, String tenantId);
    List<AiProduct> findByTenantIdOrderByUpdatedTimeDesc(String tenantId);
    boolean existsByTenantIdAndNameAndProductLink(String tenantId, String name, String productLink);

    @Query("""
        SELECT COUNT(p) > 0 FROM AiProduct p
        WHERE p.tenantId = :tenantId
          AND p.name = :name
          AND p.productLink = :productLink
          AND p.id <> :excludedId
        """)
    boolean existsDuplicateExcludingId(String tenantId, String name, String productLink, String excludedId);

    @Query("""
        SELECT p FROM AiProduct p
        WHERE p.tenantId = :tenantId
          AND (:keyword IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:status IS NULL OR p.status = :status)
        ORDER BY p.updatedTime DESC
        """)
    List<AiProduct> search(String tenantId, String keyword, AiProductStatus status);
}
