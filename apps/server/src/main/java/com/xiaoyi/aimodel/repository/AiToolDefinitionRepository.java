package com.xiaoyi.aimodel.repository;

import com.xiaoyi.aimodel.entity.AiToolDefinition;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AiToolDefinitionRepository extends PageableRepository<AiToolDefinition, String> {

    AiToolDefinition save(AiToolDefinition toolDefinition);

    AiToolDefinition update(AiToolDefinition toolDefinition);

    Optional<AiToolDefinition> findByToolCodeAndTenantId(String toolCode, String tenantId);

    boolean existsByToolCodeAndTenantId(String toolCode, String tenantId);

    List<AiToolDefinition> findByTenantId(String tenantId);

    List<AiToolDefinition> findByTenantIdAndStatus(String tenantId, AiConfigStatus status);
}
