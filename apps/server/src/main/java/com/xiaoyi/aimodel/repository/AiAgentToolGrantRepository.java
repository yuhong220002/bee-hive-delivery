package com.xiaoyi.aimodel.repository;

import com.xiaoyi.aimodel.entity.AiAgentToolGrant;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AiAgentToolGrantRepository extends CrudRepository<AiAgentToolGrant, String> {

    AiAgentToolGrant save(AiAgentToolGrant grant);

    AiAgentToolGrant update(AiAgentToolGrant grant);

    List<AiAgentToolGrant> findByAgentIdAndTenantId(String agentId, String tenantId);

    List<AiAgentToolGrant> findByAgentIdAndTenantIdAndStatus(String agentId, String tenantId, AiConfigStatus status);

    Optional<AiAgentToolGrant> findByAgentIdAndToolCodeAndTenantId(String agentId, String toolCode, String tenantId);

    void deleteByAgentIdAndTenantId(String agentId, String tenantId);

    void deleteByAgentIdAndToolCodeAndTenantId(String agentId, String toolCode, String tenantId);
}
