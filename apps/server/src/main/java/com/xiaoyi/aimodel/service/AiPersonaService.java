package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.AiPersonaCreateRequest;
import com.xiaoyi.aimodel.dto.AiPersonaUpdateRequest;
import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiPersonaConflictException;
import com.xiaoyi.aimodel.exception.AiPersonaNotFoundException;
import com.xiaoyi.aimodel.repository.AiPersonaRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class AiPersonaService {
    private final AiPersonaRepository personaRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AuditService auditService;

    public AiPersonaService(
        AiPersonaRepository personaRepository,
        TenantContextAccessor tenantContextAccessor,
        AuditService auditService
    ) {
        this.personaRepository = personaRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.auditService = auditService;
    }

    public AiPersona create(String tenantId, AiPersonaCreateRequest request) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiPersona persona = tenantContextAccessor.withTenantId(systemTenant, () -> {
            if (personaRepository.existsByPersonaCodeAndTenantId(request.personaCode(), systemTenant)) {
                throw new AiPersonaConflictException("Persona already exists: " + request.personaCode());
            }
            AiPersona created = new AiPersona();
            created.setPersonaCode(request.personaCode());
            created.setPersonaName(request.personaName());
            created.setSystemPrompt(request.systemPrompt());
            created.setTemperature(request.temperature());
            created.setMaxTokens(request.maxTokens());
            created.setMaxHistoryMessages(request.maxHistoryMessages());
            created.setCategory(request.category());
            created.setStatus(AiConfigStatus.ENABLED);
            created.setDescription(request.description());
            return personaRepository.save(created);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PERSONA", persona.getPersonaCode(), "SUCCESS", null, null);
        return persona;
    }

    public List<AiPersona> list(AiConfigCategory category) {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> {
            if (category == null) {
                return personaRepository.findByTenantId(systemTenant);
            }
            return personaRepository.findByTenantIdAndCategory(systemTenant, category);
        });
    }

    public AiPersona getById(String personaId) {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> personaRepository.findByIdAndTenantId(personaId, systemTenant)
            .orElseThrow(() -> new AiPersonaNotFoundException("Persona not found: " + personaId)));
    }

    public AiPersona update(String tenantId, String personaId, AiPersonaUpdateRequest request) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiPersona updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiPersona persona = personaRepository.findByIdAndTenantId(personaId, systemTenant)
                .orElseThrow(() -> new AiPersonaNotFoundException("Persona not found: " + personaId));
            if (request.personaName() != null) {
                persona.setPersonaName(request.personaName());
            }
            if (request.systemPrompt() != null) {
                persona.setSystemPrompt(request.systemPrompt());
            }
            if (request.temperature() != null) {
                persona.setTemperature(request.temperature());
            }
            if (request.maxTokens() != null) {
                persona.setMaxTokens(request.maxTokens());
            }
            if (request.maxHistoryMessages() != null) {
                persona.setMaxHistoryMessages(request.maxHistoryMessages());
            }
            if (request.category() != null) {
                persona.setCategory(request.category());
            }
            if (request.description() != null) {
                persona.setDescription(request.description());
            }
            return personaRepository.update(persona);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PERSONA", updated.getPersonaCode(), "SUCCESS", null, null);
        return updated;
    }

    public AiPersona updateStatus(String tenantId, String personaId, AiConfigStatus status) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiPersona updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiPersona persona = personaRepository.findByIdAndTenantId(personaId, systemTenant)
                .orElseThrow(() -> new AiPersonaNotFoundException("Persona not found: " + personaId));
            persona.setStatus(status);
            return personaRepository.update(persona);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PERSONA", updated.getPersonaCode(), "SUCCESS", null, null);
        return updated;
    }

    private void requireSystemTenantWrite(String tenantId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            throw new AiPermissionDeniedException("Only system tenant can manage personas");
        }
    }
}
