package com.xiaoyi.platformconfig.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.platformconfig.entity.PlatformConfig;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface PlatformConfigRepository extends PageableRepository<PlatformConfig, String> {

    PlatformConfig save(PlatformConfig config);

    PlatformConfig update(PlatformConfig config);

    Optional<PlatformConfig> findByIdAndTenantId(String id, String tenantId);

    Optional<PlatformConfig> findByTenantIdAndModuleCodeAndConfigCode(String tenantId, String moduleCode, String configCode);

    boolean existsByTenantIdAndModuleCodeAndConfigCode(String tenantId, String moduleCode, String configCode);

    List<PlatformConfig> findByTenantIdAndModuleCode(String tenantId, String moduleCode);

    List<PlatformConfig> findByTenantId(String tenantId);

    void delete(PlatformConfig config);

    @Query(value = """
        UPDATE xy_platform_config
        SET config_value = :newValue, updated_time = CURRENT_TIMESTAMP
        WHERE tenant_id = :tenantId
          AND module_code = :moduleCode
          AND config_code = :configCode
          AND ((:expectedValue IS NULL AND config_value IS NULL) OR config_value = :expectedValue)
        """, nativeQuery = true)
    long compareAndSetConfigValue(
        String tenantId,
        String moduleCode,
        String configCode,
        String expectedValue,
        String newValue
    );
}
