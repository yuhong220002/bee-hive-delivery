package com.xiaoyi.aimodel.repository;

import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

/**
 * AI Agent 数据访问接口
 */
@Repository
@TenantFiltering
public interface AiAgentRepository extends CrudRepository<AiAgent, String> {

    /**
     * 保存 Agent
     */
    AiAgent save(AiAgent agent);

    /**
     * 更新 Agent
     */
    AiAgent update(AiAgent agent);

    /**
     * 根据 ID 和租户查询
     */
    Optional<AiAgent> findByIdAndTenantId(String id, String tenantId);

    /**
     * 根据 Agent 编码和租户查询
     */
    Optional<AiAgent> findByAgentCodeAndTenantId(String agentCode, String tenantId);

    /**
     * 检查 Agent 编码是否存在
     */
    boolean existsByAgentCodeAndTenantId(String agentCode, String tenantId);

    /**
     * 查询租户的所有 Agent
     */
    List<AiAgent> findByTenantId(String tenantId);

    /**
     * 查询租户的所有启用的 Agent
     */
    List<AiAgent> findByTenantIdAndStatus(String tenantId, AiConfigStatus status);
}
