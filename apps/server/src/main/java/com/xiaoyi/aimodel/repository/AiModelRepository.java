package com.xiaoyi.aimodel.repository;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AiModelRepository extends PageableRepository<AiModel, String> {

    AiModel save(AiModel model);

    AiModel update(AiModel model);

    Optional<AiModel> findByProviderCodeAndModelCodeAndTenantId(String providerCode, String modelCode, String tenantId);

    boolean existsByProviderCodeAndModelCodeAndTenantId(String providerCode, String modelCode, String tenantId);

    List<AiModel> findByTenantId(String tenantId);

    List<AiModel> findByTenantIdAndStatus(String tenantId, AiConfigStatus status);
}
