package com.xiaoyi.aimodel.repository;

import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AiPersonaRepository extends PageableRepository<AiPersona, String> {

    AiPersona save(AiPersona persona);

    AiPersona update(AiPersona persona);

    Optional<AiPersona> findByIdAndTenantId(String id, String tenantId);

    Optional<AiPersona> findByPersonaCodeAndTenantId(String personaCode, String tenantId);

    boolean existsByPersonaCodeAndTenantId(String personaCode, String tenantId);

    List<AiPersona> findByTenantId(String tenantId);

    List<AiPersona> findByTenantIdAndCategory(String tenantId, AiConfigCategory category);

    List<AiPersona> findByTenantIdAndStatus(String tenantId, AiConfigStatus status);
}
