package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.AiToolDefinitionCreateRequest;
import com.xiaoyi.aimodel.entity.AiToolDefinition;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiToolDefinitionConflictException;
import com.xiaoyi.aimodel.exception.AiToolDefinitionNotFoundException;
import com.xiaoyi.aimodel.repository.AiToolDefinitionRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class AiToolDefinitionService {
    private final AiToolDefinitionRepository toolDefinitionRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AuditService auditService;

    public AiToolDefinitionService(
        AiToolDefinitionRepository toolDefinitionRepository,
        TenantContextAccessor tenantContextAccessor,
        AuditService auditService
    ) {
        this.toolDefinitionRepository = toolDefinitionRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.auditService = auditService;
    }

    public AiToolDefinition create(String tenantId, AiToolDefinitionCreateRequest request) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiToolDefinition created = tenantContextAccessor.withTenantId(systemTenant, () -> {
            if (toolDefinitionRepository.existsByToolCodeAndTenantId(request.toolCode(), systemTenant)) {
                throw new AiToolDefinitionConflictException("Tool already exists: " + request.toolCode());
            }
            AiToolDefinition toolDefinition = new AiToolDefinition();
            toolDefinition.setToolCode(request.toolCode());
            toolDefinition.setToolName(request.toolName());
            if (request.riskLevel() != null) {
                toolDefinition.setRiskLevel(request.riskLevel());
            }
            if (request.sideEffect() != null) {
                toolDefinition.setSideEffect(request.sideEffect());
            }
            toolDefinition.setInputSchema(request.inputSchema());
            toolDefinition.setDescription(request.description());
            toolDefinition.setStatus(AiConfigStatus.ENABLED);
            return toolDefinitionRepository.save(toolDefinition);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_TOOL_DEFINITION", created.getToolCode(), "SUCCESS", null, null);
        return created;
    }

    public List<AiToolDefinition> list() {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> toolDefinitionRepository.findByTenantId(systemTenant));
    }

    public AiToolDefinition getByToolCode(String toolCode) {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> toolDefinitionRepository.findByToolCodeAndTenantId(toolCode, systemTenant)
            .orElseThrow(() -> new AiToolDefinitionNotFoundException("Tool not found: " + toolCode)));
    }

    public AiToolDefinition updateStatus(String tenantId, String toolCode, AiConfigStatus status) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiToolDefinition updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiToolDefinition tool = toolDefinitionRepository.findByToolCodeAndTenantId(toolCode, systemTenant)
                .orElseThrow(() -> new AiToolDefinitionNotFoundException("Tool not found: " + toolCode));
            tool.setStatus(status);
            return toolDefinitionRepository.update(tool);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_TOOL_DEFINITION", toolCode, "SUCCESS", null, null);
        return updated;
    }

    private void requireSystemTenantWrite(String tenantId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            throw new AiPermissionDeniedException("Only system tenant can manage tools");
        }
    }
}
