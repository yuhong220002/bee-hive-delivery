package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.exception.AiReplyStyleNotFoundException;
import com.xiaoyi.aimodel.repository.AiAgentRepository;
import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.aimodel.service.AiConfigChangedEvent;
import com.xiaoyi.aimodel.service.AiPersonaService;
import com.xiaoyi.aimodel.service.AiReplyStyleService;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.event.ApplicationEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiAgentServiceTest {

    @Mock
    private AiAgentRepository agentRepository;
    @Mock
    private AiPersonaService personaService;
    @Mock
    private AiReplyStyleService replyStyleService;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    @Mock
    private AuditService auditService;

    private AiAgentService agentService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-a");
        agentService = new AiAgentService(agentRepository, personaService, replyStyleService, tenantContextAccessor, eventPublisher, auditService);
    }

    @Test
    void createAllowsMissingReplyStyleId() {
        when(agentRepository.existsByAgentCodeAndTenantId("a1", "tenant-a")).thenReturn(false);
        when(agentRepository.save(any(AiAgent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiAgent created = agentService.create(new AiAgentService.CreateAgentCommand("a1", "客服Agent", "persona-1", null, "desc"));

        assertNull(created.getReplyStyleId());
        verify(replyStyleService, never()).getById(anyString());
    }

    @Test
    void createThrowsWhenReplyStyleIdInvalid() {
        when(agentRepository.existsByAgentCodeAndTenantId("a1", "tenant-a")).thenReturn(false);
        when(replyStyleService.getById("missing-style")).thenThrow(new AiReplyStyleNotFoundException("Reply style not found: missing-style"));

        assertThrows(AiReplyStyleNotFoundException.class, () -> agentService.create(
            new AiAgentService.CreateAgentCommand("a1", "客服Agent", "persona-1", "missing-style", "desc")
        ));

        verify(agentRepository, never()).save(any(AiAgent.class));
        verify(auditService, never()).record(anyString(), anyString(), any(), anyString(), anyString(), anyString(), any(), any());
        verify(eventPublisher, never()).publishEvent(any(AiConfigChangedEvent.class));
    }

    @Test
    void createRejectsDisabledReplyStyleWhenBinding() {
        when(agentRepository.existsByAgentCodeAndTenantId("a1", "tenant-a")).thenReturn(false);
        when(replyStyleService.getById("style-1")).thenReturn(buildReplyStyle("style-1", AiConfigStatus.DISABLED));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> agentService.create(
            new AiAgentService.CreateAgentCommand("a1", "客服Agent", "persona-1", "style-1", "desc")
        ));

        assertEquals("Reply style is disabled and cannot be newly bound: style-1", ex.getMessage());
        verify(agentRepository, never()).save(any(AiAgent.class));
        verify(auditService, never()).record(anyString(), anyString(), any(), anyString(), anyString(), anyString(), any(), any());
        verify(eventPublisher, never()).publishEvent(any(AiConfigChangedEvent.class));
    }

    @Test
    void createPublishesAuditAndConfigChangedEvent() {
        when(agentRepository.existsByAgentCodeAndTenantId("a1", "tenant-a")).thenReturn(false);
        when(agentRepository.save(any(AiAgent.class))).thenAnswer(invocation -> {
            AiAgent saved = invocation.getArgument(0);
            saved.setId("agent-1");
            return saved;
        });

        AiAgent created = agentService.create(new AiAgentService.CreateAgentCommand("a1", "客服Agent", "persona-1", null, "desc"));

        assertEquals("agent-1", created.getId());
        verify(auditService).record("tenant-a", "TENANT", com.xiaoyi.audit.enums.AuditAction.CONFIG_CHANGE, "AI_AGENT", "a1", "SUCCESS", null, null);
        ArgumentCaptor<AiConfigChangedEvent> eventCaptor = ArgumentCaptor.forClass(AiConfigChangedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertEquals("tenant-a", eventCaptor.getValue().tenantId());
        assertEquals(AiConfigChangedEvent.ChangeType.AGENT, eventCaptor.getValue().changeType());
    }

    @Test
    void updateClearsReplyStyleWhenRequested() {
        AiAgent agent = buildAgent();
        agent.setReplyStyleId("style-1");
        when(agentRepository.findByIdAndTenantId("agent-1", "tenant-a")).thenReturn(Optional.of(agent));
        when(agentRepository.update(any(AiAgent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiAgent updated = agentService.update("agent-1", new AiAgentService.UpdateAgentCommand(null, null, null, true, null));

        assertNull(updated.getReplyStyleId());
    }

    @Test
    void updateThrowsWhenClearAndReplyStyleBothProvided() {
        assertThrows(IllegalArgumentException.class, () -> agentService.update(
            "agent-1",
            new AiAgentService.UpdateAgentCommand(null, null, "style-1", true, null)
        ));
    }

    @Test
    void updateBindsReplyStyleWhenProvided() {
        AiAgent agent = buildAgent();
        when(agentRepository.findByIdAndTenantId("agent-1", "tenant-a")).thenReturn(Optional.of(agent));
        when(replyStyleService.getById("style-1")).thenReturn(buildReplyStyle("style-1", AiConfigStatus.ENABLED));
        when(agentRepository.update(any(AiAgent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiAgent updated = agentService.update("agent-1", new AiAgentService.UpdateAgentCommand(null, null, "style-1", false, null));

        assertEquals("style-1", updated.getReplyStyleId());
        verify(replyStyleService).getById("style-1");
    }

    @Test
    void updateRejectsDisabledReplyStyleWhenBinding() {
        AiAgent agent = buildAgent();
        when(agentRepository.findByIdAndTenantId("agent-1", "tenant-a")).thenReturn(Optional.of(agent));
        when(replyStyleService.getById("style-1")).thenReturn(buildReplyStyle("style-1", AiConfigStatus.DISABLED));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> agentService.update(
            "agent-1",
            new AiAgentService.UpdateAgentCommand(null, null, "style-1", false, null)
        ));

        assertEquals("Reply style is disabled and cannot be newly bound: style-1", ex.getMessage());
        verify(agentRepository, never()).update(any(AiAgent.class));
        verify(auditService, never()).record(anyString(), anyString(), any(), anyString(), anyString(), anyString(), any(), any());
        verify(eventPublisher, never()).publishEvent(any(AiConfigChangedEvent.class));
    }

    @Test
    void updatePublishesAuditAndConfigChangedEvent() {
        AiAgent agent = buildAgent();
        when(agentRepository.findByIdAndTenantId("agent-1", "tenant-a")).thenReturn(Optional.of(agent));
        when(agentRepository.update(any(AiAgent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiAgent updated = agentService.update("agent-1", new AiAgentService.UpdateAgentCommand("新名称", null, null, false, "new desc"));

        assertEquals("新名称", updated.getAgentName());
        verify(auditService).record("tenant-a", "TENANT", com.xiaoyi.audit.enums.AuditAction.CONFIG_CHANGE, "AI_AGENT", "a1", "SUCCESS", null, null);
        ArgumentCaptor<AiConfigChangedEvent> eventCaptor = ArgumentCaptor.forClass(AiConfigChangedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertEquals("tenant-a", eventCaptor.getValue().tenantId());
        assertEquals(AiConfigChangedEvent.ChangeType.AGENT, eventCaptor.getValue().changeType());
    }

    private AiReplyStyle buildReplyStyle(String id, AiConfigStatus status) {
        AiReplyStyle replyStyle = new AiReplyStyle();
        replyStyle.setId(id);
        replyStyle.setStatus(status);
        return replyStyle;
    }

    private AiAgent buildAgent() {
        AiAgent agent = new AiAgent();
        agent.setId("agent-1");
        agent.setTenantId("tenant-a");
        agent.setAgentCode("a1");
        agent.setAgentName("客服Agent");
        agent.setPersonaId("persona-1");
        return agent;
    }
}
