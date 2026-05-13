package com.xiaoyi.aimodel.repository;

import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AiProviderRepository extends PageableRepository<AiProvider, String> {

    AiProvider save(AiProvider provider);

    AiProvider update(AiProvider provider);

    Optional<AiProvider> findByProviderCodeAndTenantId(String providerCode, String tenantId);

    boolean existsByProviderCodeAndTenantId(String providerCode, String tenantId);

    List<AiProvider> findByTenantId(String tenantId);

    List<AiProvider> findByTenantIdAndStatus(String tenantId, AiConfigStatus status);
}
