package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.exception.AiAgentConflictException;
import com.xiaoyi.aimodel.exception.AiAgentNotFoundException;
import com.xiaoyi.aimodel.repository.AiAgentRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.event.ApplicationEventPublisher;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class AiAgentService {

    private final AiAgentRepository agentRepository;
    private final AiPersonaService personaService;
    private final AiReplyStyleService replyStyleService;
    private final TenantContextAccessor tenantContextAccessor;
    private final ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    private final AuditService auditService;

    public AiAgent create(CreateAgentCommand command) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();

        if (agentRepository.existsByAgentCodeAndTenantId(command.agentCode(), tenantId)) {
            throw new AiAgentConflictException("Agent already exists: " + command.agentCode());
        }

        personaService.getById(command.personaId());
        if (command.replyStyleId() != null) {
            validateReplyStyleForBinding(command.replyStyleId());
        }

        AiAgent agent = new AiAgent();
        agent.setAgentCode(command.agentCode());
        agent.setAgentName(command.agentName());
        agent.setPersonaId(command.personaId());
        agent.setReplyStyleId(command.replyStyleId());
        agent.setStatus(AiConfigStatus.ENABLED);
        agent.setDescription(command.description());

        AiAgent created = agentRepository.save(agent);

        log.info("ai agent created agentCode={} personaId={} replyStyleId={} tenantId={}",
            command.agentCode(), command.personaId(), command.replyStyleId(), tenantId);

        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_AGENT", created.getAgentCode(), "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(tenantId, null, null, AiConfigChangedEvent.ChangeType.AGENT));

        return created;
    }

    public AiAgent update(String agentId, UpdateAgentCommand command) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();

        if (command.clearReplyStyle() && command.replyStyleId() != null) {
            throw new IllegalArgumentException("clearReplyStyle and replyStyleId cannot be used together");
        }

        AiAgent agent = agentRepository.findByIdAndTenantId(agentId, tenantId)
            .orElseThrow(() -> new AiAgentNotFoundException("Agent not found: " + agentId));

        if (command.personaId() != null) {
            personaService.getById(command.personaId());
            agent.setPersonaId(command.personaId());
        }
        if (command.replyStyleId() != null) {
            validateReplyStyleForBinding(command.replyStyleId());
            agent.setReplyStyleId(command.replyStyleId());
        } else if (command.clearReplyStyle()) {
            agent.setReplyStyleId(null);
        }
        if (command.agentName() != null) {
            agent.setAgentName(command.agentName());
        }
        if (command.description() != null) {
            agent.setDescription(command.description());
        }

        AiAgent updated = agentRepository.update(agent);

        log.info("ai agent updated agentId={} agentCode={} personaId={} replyStyleId={} tenantId={}",
            agentId, agent.getAgentCode(), agent.getPersonaId(), agent.getReplyStyleId(), tenantId);

        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_AGENT", updated.getAgentCode(), "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(tenantId, null, null, AiConfigChangedEvent.ChangeType.AGENT));

        return updated;
    }

    public AiAgent updateStatus(String agentId, AiConfigStatus status) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();

        AiAgent agent = agentRepository.findByIdAndTenantId(agentId, tenantId)
            .orElseThrow(() -> new AiAgentNotFoundException("Agent not found: " + agentId));

        agent.setStatus(status);
        AiAgent updated = agentRepository.update(agent);

        log.info("ai agent status updated agentId={} status={} tenantId={}",
            agentId, status, tenantId);

        auditService.record(tenantId, "TENANT", AuditAction.CONFIG_CHANGE, "AI_AGENT", updated.getAgentCode(), "SUCCESS", null, null);
        eventPublisher.publishEvent(new AiConfigChangedEvent(tenantId, null, null, AiConfigChangedEvent.ChangeType.AGENT));

        return updated;
    }

    public Optional<AiAgent> findById(String agentId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return agentRepository.findByIdAndTenantId(agentId, tenantId);
    }

    public Optional<AiAgent> findByAgentCode(String agentCode) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return agentRepository.findByAgentCodeAndTenantId(agentCode, tenantId);
    }

    public List<AiAgent> listAll() {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return agentRepository.findByTenantId(tenantId);
    }

    public List<AiAgent> listEnabled() {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return agentRepository.findByTenantIdAndStatus(tenantId, AiConfigStatus.ENABLED);
    }

    public AiAgent getById(String agentId) {
        return findById(agentId)
            .orElseThrow(() -> new AiAgentNotFoundException("Agent not found: " + agentId));
    }

    private void validateReplyStyleForBinding(String replyStyleId) {
        AiReplyStyle replyStyle = replyStyleService.getById(replyStyleId);
        if (replyStyle.getStatus() == AiConfigStatus.DISABLED) {
            throw new IllegalArgumentException("Reply style is disabled and cannot be newly bound: " + replyStyleId);
        }
    }

    public record CreateAgentCommand(
        String agentCode,
        String agentName,
        String personaId,
        String replyStyleId,
        String description
    ) {}

    public record UpdateAgentCommand(
        String agentName,
        String personaId,
        String replyStyleId,
        boolean clearReplyStyle,
        String description
    ) {}
}
