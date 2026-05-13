package com.xiaoyi.integration.fusion.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.integration.fusion.entity.FusionErrorLog;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.repository.PageableRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface FusionErrorLogRepository extends PageableRepository<FusionErrorLog, String> {
    FusionErrorLog save(FusionErrorLog entity);
    FusionErrorLog update(FusionErrorLog entity);
    Optional<FusionErrorLog> findByIdAndTenantId(String id, String tenantId);

    @Query(
        value = """
            SELECT e FROM FusionErrorLog e
            WHERE e.tenantId = :tenantId
              AND (:sourceType IS NULL OR e.sourceType = :sourceType)
              AND (:resourceType IS NULL OR e.resourceType = :resourceType)
              AND (:resolved IS NULL OR e.resolved = :resolved)
            ORDER BY e.createdTime DESC
            """,
        countQuery = """
            SELECT COUNT(e) FROM FusionErrorLog e
            WHERE e.tenantId = :tenantId
              AND (:sourceType IS NULL OR e.sourceType = :sourceType)
              AND (:resourceType IS NULL OR e.resourceType = :resourceType)
              AND (:resolved IS NULL OR e.resolved = :resolved)
            """
    )
    Page<FusionErrorLog> search(
        String tenantId,
        @Nullable String sourceType,
        @Nullable String resourceType,
        @Nullable Boolean resolved,
        Pageable pageable
    );
}
