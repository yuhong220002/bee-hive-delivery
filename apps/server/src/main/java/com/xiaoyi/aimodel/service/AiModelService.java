package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.AiModelCreateRequest;
import com.xiaoyi.aimodel.dto.AiModelUpdateRequest;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiMetadataSource;
import com.xiaoyi.aimodel.exception.AiModelConflictException;
import com.xiaoyi.aimodel.exception.AiModelNotFoundException;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.repository.AiModelRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.event.ApplicationEventPublisher;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class AiModelService {
    private final AiModelRepository modelRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AiProviderService providerService;
    private final ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    private final AuditService auditService;

    public AiModelService(
        AiModelRepository modelRepository,
        TenantContextAccessor tenantContextAccessor,
        AiProviderService providerService,
        ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher,
        AuditService auditService
    ) {
        this.modelRepository = modelRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.providerService = providerService;
        this.eventPublisher = eventPublisher;
        this.auditService = auditService;
    }

    public AiModel create(String tenantId, AiModelCreateRequest request) {
        requireSystemTenantWrite(tenantId);
        providerService.getSystemProvider(request.providerCode());
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiModel created = tenantContextAccessor.withTenantId(systemTenant, () -> {
            if (modelRepository.existsByProviderCodeAndModelCodeAndTenantId(request.providerCode(), request.modelCode(), systemTenant)) {
                throw new AiModelConflictException("Model already exists: " + request.providerCode() + "/" + request.modelCode());
            }
            AiModel model = new AiModel();
            model.setModelCode(request.modelCode());
            model.setProviderCode(request.providerCode());
            model.setModelName(request.modelName());
            model.setCapability(request.capability());
            model.setContextWindow(request.contextWindow());
            model.setOutputLimit(request.outputLimit());
            model.setReasoning(request.reasoning());
            model.setToolCall(request.toolCall());
            model.setCostInput(request.costInput());
            model.setCostOutput(request.costOutput());
            model.setTemperatureDefault(request.temperatureDefault());
            model.setStatus(AiConfigStatus.ENABLED);
            model.setSource(AiMetadataSource.MANUAL);
            return modelRepository.save(model);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_MODEL", created.getModelCode(), "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(systemTenant, created.getProviderCode(), created.getModelCode(), AiConfigChangedEvent.ChangeType.MODEL));
        return created;
    }

    public List<AiModel> list() {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> modelRepository.findByTenantId(systemTenant));
    }

    public AiModel update(String tenantId, String providerCode, String modelCode, AiModelUpdateRequest request) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiModel updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiModel model = modelRepository.findByProviderCodeAndModelCodeAndTenantId(providerCode, modelCode, systemTenant)
                .orElseThrow(() -> new AiModelNotFoundException("Model not found: " + providerCode + "/" + modelCode));
            if (request.modelName() != null) {
                model.setModelName(request.modelName());
            }
            if (request.capability() != null) {
                model.setCapability(request.capability());
            }
            if (request.contextWindow() != null) {
                model.setContextWindow(request.contextWindow());
            }
            if (request.outputLimit() != null) {
                model.setOutputLimit(request.outputLimit());
            }
            if (request.reasoning() != null) {
                model.setReasoning(request.reasoning());
            }
            if (request.toolCall() != null) {
                model.setToolCall(request.toolCall());
            }
            if (request.costInput() != null) {
                model.setCostInput(request.costInput());
            }
            if (request.costOutput() != null) {
                model.setCostOutput(request.costOutput());
            }
            if (request.temperatureDefault() != null) {
                model.setTemperatureDefault(request.temperatureDefault());
            }
            return modelRepository.update(model);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_MODEL", providerCode + "/" + modelCode, "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(systemTenant, updated.getProviderCode(), updated.getModelCode(), AiConfigChangedEvent.ChangeType.MODEL));
        return updated;
    }

    public AiModel updateStatus(String tenantId, String providerCode, String modelCode, AiConfigStatus status) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiModel updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiModel model = modelRepository.findByProviderCodeAndModelCodeAndTenantId(providerCode, modelCode, systemTenant)
                .orElseThrow(() -> new AiModelNotFoundException("Model not found: " + providerCode + "/" + modelCode));
            model.setStatus(status);
            return modelRepository.update(model);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_MODEL", providerCode + "/" + modelCode, "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(systemTenant, updated.getProviderCode(), updated.getModelCode(), AiConfigChangedEvent.ChangeType.MODEL));
        return updated;
    }

    public AiModel getSystemModel(String providerCode, String modelCode) {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> modelRepository.findByProviderCodeAndModelCodeAndTenantId(providerCode, modelCode, systemTenant)
            .orElseThrow(() -> new AiModelNotFoundException("Model not found: " + providerCode + "/" + modelCode)));
    }

    private void requireSystemTenantWrite(String tenantId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            throw new AiPermissionDeniedException("Only system tenant can write model");
        }
    }
}
