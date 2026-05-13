package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.AiProviderAuthCreateRequest;
import com.xiaoyi.aimodel.dto.AiProviderAuthResponse;
import com.xiaoyi.aimodel.dto.AiProviderAuthUpdateRequest;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiProviderAuthConflictException;
import com.xiaoyi.aimodel.exception.AiProviderAuthNotFoundException;
import com.xiaoyi.aimodel.repository.AiProviderAuthRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.event.ApplicationEventPublisher;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;

import java.time.LocalDateTime;
import java.util.List;

@Singleton
public class AiProviderAuthService {
    private final AiProviderAuthRepository providerAuthRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AiProviderService providerService;
    private final ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    private final AuditService auditService;
    private final EntityManager entityManager;

    public AiProviderAuthService(
        AiProviderAuthRepository providerAuthRepository,
        TenantContextAccessor tenantContextAccessor,
        AiProviderService providerService,
        ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher,
        AuditService auditService,
        EntityManager entityManager
    ) {
        this.providerAuthRepository = providerAuthRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.providerService = providerService;
        this.eventPublisher = eventPublisher;
        this.auditService = auditService;
        this.entityManager = entityManager;
    }

    public AiProviderAuth create(String tenantId, AiProviderAuthCreateRequest request) {
        requireSystemTenantWrite(tenantId);
        providerService.getSystemProvider(request.providerCode());
        AiProviderAuth created = tenantContextAccessor.withTenantId(tenantId, () -> {
            if (providerAuthRepository.findByTenantIdAndProviderCodeAndAuthType(tenantId, request.providerCode(), request.authType()).isPresent()) {
                throw new AiProviderAuthConflictException("ProviderAuth already exists for tenant/provider/authType");
            }
            AiProviderAuth auth = new AiProviderAuth();
            auth.setProviderCode(request.providerCode());
            auth.setAuthType(request.authType());
            auth.setAuthPayload(request.authPayload());
            auth.setDescription(request.description());
            auth.setStatus(AiConfigStatus.ENABLED);
            return providerAuthRepository.save(auth);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PROVIDER_AUTH", created.getProviderCode(), "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(tenantId, request.providerCode(), null, AiConfigChangedEvent.ChangeType.PROVIDER_AUTH));
        return created;
    }

    public List<AiProviderAuth> list(String tenantId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> providerAuthRepository.findByTenantId(tenantId));
    }

    @Transactional(readOnly = true)
    public List<AiProviderAuthResponse> listMasked(String tenantId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            @SuppressWarnings("unchecked")
            List<Object[]> rows = entityManager.createNativeQuery("""
                SELECT id, tenant_id, provider_code, auth_type,
                       CASE WHEN LENGTH(auth_payload) <= 4 THEN '****'
                            ELSE RIGHT(auth_payload, 4) END,
                       status, description, created_time, updated_time
                FROM xy_ai_provider_auth
                WHERE tenant_id = :tenantId
                ORDER BY provider_code
                """)
                .setParameter("tenantId", tenantId)
                .getResultList();
            return rows.stream().map(this::toMaskedResponse).toList();
        });
    }

    private AiProviderAuthResponse toMaskedResponse(Object[] row) {
        return new AiProviderAuthResponse(
            (String) row[0],                                    // id
            (String) row[1],                                    // tenantId
            (String) row[2],                                    // providerCode
            AiProviderAuthType.valueOf((String) row[3]),        // authType
            (String) row[4],                                    // authPayloadMasked (SQL-masked)
            AiConfigStatus.valueOf((String) row[5]),            // status
            (String) row[6],                                    // description
            toLocalDateTime(row[7]),                            // createdTime
            toLocalDateTime(row[8])                             // updatedTime
        );
    }

    private LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof java.sql.Timestamp ts) return ts.toLocalDateTime();
        if (value instanceof LocalDateTime ldt) return ldt;
        return null;
    }

    public AiProviderAuth update(String tenantId, String id, AiProviderAuthUpdateRequest request) {
        requireSystemTenantWrite(tenantId);
        AiProviderAuth updated = tenantContextAccessor.withTenantId(tenantId, () -> {
            AiProviderAuth auth = providerAuthRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new AiProviderAuthNotFoundException("ProviderAuth not found: " + id));
            auth.setAuthPayload(request.authPayload());
            auth.setDescription(request.description());
            return providerAuthRepository.update(auth);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PROVIDER_AUTH", id, "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(tenantId, updated.getProviderCode(), null, AiConfigChangedEvent.ChangeType.PROVIDER_AUTH));
        return updated;
    }

    public AiProviderAuth updateStatus(String tenantId, String id, AiConfigStatus status) {
        requireSystemTenantWrite(tenantId);
        AiProviderAuth updated = tenantContextAccessor.withTenantId(tenantId, () -> {
            AiProviderAuth auth = providerAuthRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new AiProviderAuthNotFoundException("ProviderAuth not found: " + id));
            auth.setStatus(status);
            return providerAuthRepository.update(auth);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_PROVIDER_AUTH", id, "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(tenantId, updated.getProviderCode(), null, AiConfigChangedEvent.ChangeType.PROVIDER_AUTH));
        return updated;
    }

    public String getPayload(AiProviderAuth auth) {
        return auth.getAuthPayload();
    }

    public AiProviderAuth findEnabledAuthWithFallback(String tenantId, String providerCode) {
        AiProviderAuth tenantAuth = tenantContextAccessor.withTenantId(
            tenantId,
            () -> providerAuthRepository
                .findByTenantIdAndProviderCodeAndAuthType(tenantId, providerCode, com.xiaoyi.aimodel.enums.AiProviderAuthType.API_KEY)
                .filter(value -> value.getStatus() == AiConfigStatus.ENABLED)
                .orElse(null)
        );
        if (tenantAuth != null) {
            return tenantAuth;
        }
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(
            systemTenant,
            () -> providerAuthRepository
                .findByTenantIdAndProviderCodeAndAuthType(systemTenant, providerCode, com.xiaoyi.aimodel.enums.AiProviderAuthType.API_KEY)
                .filter(value -> value.getStatus() == AiConfigStatus.ENABLED)
                .orElse(null)
        );
    }

    private void requireSystemTenantWrite(String tenantId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            throw new AiPermissionDeniedException("Only system tenant can write providerAuth");
        }
    }
}
