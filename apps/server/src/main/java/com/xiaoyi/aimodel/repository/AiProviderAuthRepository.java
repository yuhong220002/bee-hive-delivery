package com.xiaoyi.aimodel.repository;

import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AiProviderAuthRepository extends PageableRepository<AiProviderAuth, String> {

    AiProviderAuth save(AiProviderAuth auth);

    AiProviderAuth update(AiProviderAuth auth);

    Optional<AiProviderAuth> findByIdAndTenantId(String id, String tenantId);

    Optional<AiProviderAuth> findByTenantIdAndProviderCodeAndAuthType(String tenantId, String providerCode, AiProviderAuthType authType);

    List<AiProviderAuth> findByTenantId(String tenantId);

    List<AiProviderAuth> findByTenantIdAndStatus(String tenantId, AiConfigStatus status);

    List<AiProviderAuth> findByTenantIdAndProviderCodeAndStatus(String tenantId, String providerCode, AiConfigStatus status);
}
