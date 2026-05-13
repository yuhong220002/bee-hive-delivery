package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.AiReplyStyleCreateRequest;
import com.xiaoyi.aimodel.dto.AiReplyStyleUpdateRequest;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.exception.AiReplyStyleConflictException;
import com.xiaoyi.aimodel.exception.AiReplyStyleNotFoundException;
import com.xiaoyi.aimodel.exception.AiReplyStylePermissionDeniedException;
import com.xiaoyi.aimodel.repository.AiReplyStyleRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class AiReplyStyleService {
    private final AiReplyStyleRepository replyStyleRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AuditService auditService;

    public AiReplyStyleService(
        AiReplyStyleRepository replyStyleRepository,
        TenantContextAccessor tenantContextAccessor,
        AuditService auditService
    ) {
        this.replyStyleRepository = replyStyleRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.auditService = auditService;
    }

    public AiReplyStyle create(String tenantId, AiReplyStyleCreateRequest request) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiReplyStyle replyStyle = tenantContextAccessor.withTenantId(systemTenant, () -> {
            if (replyStyleRepository.existsByStyleCodeAndTenantId(request.styleCode(), systemTenant)) {
                throw new AiReplyStyleConflictException("Reply style already exists: " + request.styleCode());
            }
            AiReplyStyle created = new AiReplyStyle();
            created.setStyleCode(request.styleCode());
            created.setStyleName(request.styleName());
            created.setStylePrompt(request.stylePrompt());
            created.setCategory(request.category());
            created.setStatus(AiConfigStatus.ENABLED);
            created.setDescription(request.description());
            return replyStyleRepository.save(created);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_REPLY_STYLE", replyStyle.getStyleCode(), "SUCCESS", null, null);
        return replyStyle;
    }

    public List<AiReplyStyle> list(AiConfigCategory category) {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> {
            if (category == null) {
                return replyStyleRepository.findByTenantId(systemTenant);
            }
            return replyStyleRepository.findByTenantIdAndCategory(systemTenant, category);
        });
    }

    public AiReplyStyle getById(String replyStyleId) {
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> replyStyleRepository.findByIdAndTenantId(replyStyleId, systemTenant)
            .orElseThrow(() -> new AiReplyStyleNotFoundException("Reply style not found: " + replyStyleId)));
    }

    public AiReplyStyle update(String tenantId, String replyStyleId, AiReplyStyleUpdateRequest request) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiReplyStyle updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiReplyStyle replyStyle = replyStyleRepository.findByIdAndTenantId(replyStyleId, systemTenant)
                .orElseThrow(() -> new AiReplyStyleNotFoundException("Reply style not found: " + replyStyleId));
            if (request.styleName() != null) {
                replyStyle.setStyleName(request.styleName());
            }
            if (request.stylePrompt() != null) {
                if (request.stylePrompt().isBlank()) {
                    throw new IllegalArgumentException("stylePrompt must not be blank");
                }
                replyStyle.setStylePrompt(request.stylePrompt());
            }
            if (request.category() != null) {
                replyStyle.setCategory(request.category());
            }
            if (request.description() != null) {
                replyStyle.setDescription(request.description());
            }
            return replyStyleRepository.update(replyStyle);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_REPLY_STYLE", updated.getStyleCode(), "SUCCESS", null, null);
        return updated;
    }

    public AiReplyStyle updateStatus(String tenantId, String replyStyleId, AiConfigStatus status) {
        requireSystemTenantWrite(tenantId);
        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        AiReplyStyle updated = tenantContextAccessor.withTenantId(systemTenant, () -> {
            AiReplyStyle replyStyle = replyStyleRepository.findByIdAndTenantId(replyStyleId, systemTenant)
                .orElseThrow(() -> new AiReplyStyleNotFoundException("Reply style not found: " + replyStyleId));
            replyStyle.setStatus(status);
            return replyStyleRepository.update(replyStyle);
        });
        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_REPLY_STYLE", updated.getStyleCode(), "SUCCESS", null, null);
        return updated;
    }

    private void requireSystemTenantWrite(String tenantId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            throw new AiReplyStylePermissionDeniedException("Only system tenant can manage reply styles");
        }
    }
}
