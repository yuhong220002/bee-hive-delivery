package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.AiProviderCreateRequest;
import com.xiaoyi.aimodel.dto.AiProviderUpdateRequest;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiMetadataSource;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiProviderConflictException;
import com.xiaoyi.aimodel.exception.AiProviderNotFoundException;
import com.xiaoyi.aimodel.repository.AiProviderRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.event.ApplicationEventPublisher;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class AiProviderService {
    private static final int DEFAULT_TIMEOUT_SECONDS = 10;

    private final AiProviderRepository providerRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    private final AuditService auditService;

    public AiProviderService(
        AiProviderRepository providerRepository,
        TenantContextAccessor tenantContextAccessor,
        ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher,
        AuditService auditService
    ) {
        this.providerRepository = providerRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.eventPublisher = eventPublisher;
        this.auditService = auditService;
    }

    public AiProvider create(String tenantId, AiProviderCreateRequest request) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiProvider provider = tenantContextAccessor.withTenantId(systemTenant, () -> {
            if (providerRepository.existsByProviderCodeAndTenantId(request.providerCode(), systemTenant)) {
                throw new AiProviderConflictException("Provider already exists: " + request.providerCode());
            }
            AiProvider created = new AiProvider();
            created.setProviderCode(request.providerCode());
            created.setProviderType(request.providerType());
            created.setBaseUrl(request.baseUrl());
            created.setDocUrl(request.docUrl());
            created.setTimeoutSeconds(resolveTimeoutSeconds(request.timeoutSeconds()));
            created.setDescription(request.description());
            created.setStatus(AiConfigStatus.ENABLED);
            created.setSource(AiMetadataSource.MANUAL);
            return providerRepository.save(created);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PROVIDER", provider.getProviderCode(), "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(systemTenant, provider.getProviderCode(), null, AiConfigChangedEvent.ChangeType.PROVIDER));
        return provider;
    }

    public List<AiProvider> list() {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> providerRepository.findByTenantId(systemTenant));
    }

    public AiProvider update(String tenantId, String providerCode, AiProviderUpdateRequest request) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiProvider updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiProvider provider = providerRepository.findByProviderCodeAndTenantId(providerCode, systemTenant)
                .orElseThrow(() -> new AiProviderNotFoundException("Provider not found: " + providerCode));
            if (request.providerType() != null) {
                provider.setProviderType(request.providerType());
            }
            if (request.baseUrl() != null) {
                provider.setBaseUrl(request.baseUrl());
            }
            if (request.docUrl() != null) {
                provider.setDocUrl(request.docUrl());
            }
            if (request.timeoutSeconds() != null) {
                provider.setTimeoutSeconds(resolveTimeoutSeconds(request.timeoutSeconds()));
            }
            if (request.description() != null) {
                provider.setDescription(request.description());
            }
            return providerRepository.update(provider);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PROVIDER", providerCode, "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(systemTenant, providerCode, null, AiConfigChangedEvent.ChangeType.PROVIDER));
        return updated;
    }

    public AiProvider updateStatus(String tenantId, String providerCode, AiConfigStatus status) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiProvider updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiProvider provider = providerRepository.findByProviderCodeAndTenantId(providerCode, systemTenant)
                .orElseThrow(() -> new AiProviderNotFoundException("Provider not found: " + providerCode));
            provider.setStatus(status);
            return providerRepository.update(provider);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PROVIDER", providerCode, "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(systemTenant, providerCode, null, AiConfigChangedEvent.ChangeType.PROVIDER));
        return updated;
    }

    public AiProvider getSystemProvider(String providerCode) {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> providerRepository.findByProviderCodeAndTenantId(providerCode, systemTenant)
            .orElseThrow(() -> new AiProviderNotFoundException("Provider not found: " + providerCode)));
    }

    private void requireSystemTenantWrite(String tenantId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            throw new AiPermissionDeniedException("Only system tenant can manage provider/model/providerAuth write operations");
        }
    }

    private int resolveTimeoutSeconds(Integer timeoutSeconds) {
        if (timeoutSeconds == null || timeoutSeconds <= 0) {
            return DEFAULT_TIMEOUT_SECONDS;
        }
        return timeoutSeconds;
    }
}
