package com.xiaoyi.industryknowledge.service;

import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.common.util.ValidationUtils;
import com.xiaoyi.industryknowledge.dto.CreateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.dto.UpdateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.entity.IndustryKnowledge;
import com.xiaoyi.industryknowledge.exception.IndustryKnowledgeNotFoundException;
import com.xiaoyi.industryknowledge.repository.IndustryKnowledgeRepository;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;

import java.util.List;

@Singleton
public class IndustryKnowledgeService {
    private static final String SYSTEM_ACTOR = "system";

    private final IndustryKnowledgeRepository industryKnowledgeRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AuditService auditService;

    public IndustryKnowledgeService(
        IndustryKnowledgeRepository industryKnowledgeRepository,
        TenantContextAccessor tenantContextAccessor,
        AuditService auditService
    ) {
        this.industryKnowledgeRepository = industryKnowledgeRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.auditService = auditService;
    }

    public List<IndustryKnowledge> list() {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return industryKnowledgeRepository.findByTenantIdOrderByUpdatedTimeDesc(tenantId);
    }

    public IndustryKnowledge detail(String knowledgeId) {
        return getById(knowledgeId, tenantContextAccessor.getRequiredTenantId());
    }

    @Transactional
    public IndustryKnowledge create(String tenantId, CreateIndustryKnowledgeRequest request, String operatorName) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            IndustryKnowledge knowledge = new IndustryKnowledge();
            knowledge.setQuestion(normalizeQuestion(request.question()));
            knowledge.setAnswer(normalizeAnswer(request.answer()));
            IndustryKnowledge created = industryKnowledgeRepository.save(knowledge);
            auditService.record(resolveActor(operatorName), "USER", AuditAction.CREATE, "INDUSTRY_KNOWLEDGE", created.getId(), "SUCCESS", null, null);
            return created;
        });
    }

    @Transactional
    public IndustryKnowledge update(String tenantId, String knowledgeId, UpdateIndustryKnowledgeRequest request, String operatorName) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            IndustryKnowledge knowledge = getById(knowledgeId, tenantId);
            knowledge.setQuestion(normalizeQuestion(request.question()));
            knowledge.setAnswer(normalizeAnswer(request.answer()));
            IndustryKnowledge updated = industryKnowledgeRepository.update(knowledge);
            auditService.record(resolveActor(operatorName), "USER", AuditAction.UPDATE, "INDUSTRY_KNOWLEDGE", updated.getId(), "SUCCESS", null, null);
            return updated;
        });
    }

    @Transactional
    public void delete(String tenantId, String knowledgeId, String operatorName) {
        tenantContextAccessor.withTenantId(tenantId, () -> {
            IndustryKnowledge knowledge = getById(knowledgeId, tenantId);
            industryKnowledgeRepository.delete(knowledge);
            auditService.record(resolveActor(operatorName), "USER", AuditAction.DELETE, "INDUSTRY_KNOWLEDGE", knowledgeId, "SUCCESS", null, null);
        });
    }

    public IndustryKnowledge getById(String knowledgeId, String tenantId) {
        if (knowledgeId == null || knowledgeId.isBlank()) {
            throw new IllegalArgumentException("knowledgeId不能为空");
        }
        return industryKnowledgeRepository.findByIdAndTenantId(knowledgeId, tenantId)
            .orElseThrow(() -> new IndustryKnowledgeNotFoundException("行业知识不存在"));
    }

    private static String normalizeQuestion(String value) {
        return ValidationUtils.normalizeRequired(value, "问题不能为空", 500);
    }

    private static String normalizeAnswer(String value) {
        return ValidationUtils.normalizeRequired(value, "回答不能为空", 5000);
    }

    private static String resolveActor(String operatorName) {
        String normalized = ValidationUtils.normalizeNullable(operatorName, 100);
        return normalized == null ? SYSTEM_ACTOR : normalized;
    }
}
