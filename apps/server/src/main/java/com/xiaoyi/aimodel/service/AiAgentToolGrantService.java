package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.AiAgentToolGrantItem;
import com.xiaoyi.aimodel.entity.AiAgentToolGrant;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.repository.AiAgentToolGrantRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;

import java.util.ArrayList;
import java.util.List;

@Singleton
public class AiAgentToolGrantService {
    private final AiAgentToolGrantRepository grantRepository;
    private final AiAgentService agentService;
    private final AiToolDefinitionService toolDefinitionService;
    private final TenantContextAccessor tenantContextAccessor;
    private final AuditService auditService;

    public AiAgentToolGrantService(
        AiAgentToolGrantRepository grantRepository,
        AiAgentService agentService,
        AiToolDefinitionService toolDefinitionService,
        TenantContextAccessor tenantContextAccessor,
        AuditService auditService
    ) {
        this.grantRepository = grantRepository;
        this.agentService = agentService;
        this.toolDefinitionService = toolDefinitionService;
        this.tenantContextAccessor = tenantContextAccessor;
        this.auditService = auditService;
    }

    public List<AiAgentToolGrant> listByAgent(String agentId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        agentService.getById(agentId);
        return grantRepository.findByAgentIdAndTenantId(agentId, tenantId);
    }

    public List<AiAgentToolGrant> listEnabledByAgent(String agentId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return grantRepository.findByAgentIdAndTenantIdAndStatus(agentId, tenantId, AiConfigStatus.ENABLED);
    }

    @Transactional
    public List<AiAgentToolGrant> replaceByAgent(String agentId, List<AiAgentToolGrantItem> items) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        agentService.getById(agentId);
        grantRepository.deleteByAgentIdAndTenantId(agentId, tenantId);

        List<AiAgentToolGrant> created = new ArrayList<>();
        for (AiAgentToolGrantItem item : items) {
            toolDefinitionService.getByToolCode(item.toolCode());
            AiAgentToolGrant grant = new AiAgentToolGrant();
            grant.setAgentId(agentId);
            grant.setToolCode(item.toolCode());
            grant.setConstraints(item.constraints());
            grant.setDescription(item.description());
            grant.setStatus(AiConfigStatus.ENABLED);
            created.add(grantRepository.save(grant));
        }

        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_AGENT_TOOL_GRANT", agentId, "SUCCESS", null, null);
        return created;
    }

    @Transactional
    public void remove(String agentId, String toolCode) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        grantRepository.deleteByAgentIdAndToolCodeAndTenantId(agentId, toolCode, tenantId);
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_AGENT_TOOL_GRANT", agentId + ":" + toolCode, "SUCCESS", null, null);
    }
}
