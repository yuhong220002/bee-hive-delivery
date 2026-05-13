package com.xiaoyi.juzi;

import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.exception.AiModelNotFoundException;
import com.xiaoyi.aimodel.exception.AiProviderNotFoundException;
import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.aimodel.service.AiModelService;
import com.xiaoyi.aimodel.service.AiProviderService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziAgentBindingStatus;
import com.xiaoyi.juzi.repository.JuziAgentBindingRepository;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JuziAgentBindingServiceTest {

    @Mock
    private JuziAgentBindingRepository bindingRepository;
    @Mock
    private AiAgentService agentService;
    @Mock
    private AiProviderService providerService;
    @Mock
    private AiModelService modelService;
    @Mock
    private TenantContextAccessor tenantContextAccessor;

    private JuziAgentBindingService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new JuziAgentBindingService(bindingRepository, agentService, providerService, modelService, tenantContextAccessor);
    }

    @Test
    void createOrUpdateCreatesBindingForExistingVersion() {
        when(agentService.getById("agent-1")).thenReturn(new AiAgent());
        when(providerService.getSystemProvider("zhipuai-coding-plan")).thenReturn(null);
        when(modelService.getSystemModel("zhipuai-coding-plan", "glm-4.7")).thenReturn(null);
        when(bindingRepository.findByBindingId("tb-1")).thenReturn(Optional.empty());

        JuziAgentBinding saved = new JuziAgentBinding();
        saved.setBindingId("tb-1");
        saved.setAgentId("agent-1");
        saved.setProviderCode("zhipuai-coding-plan");
        saved.setModelCode("glm-4.7");
        saved.setStatus(JuziAgentBindingStatus.ENABLED);
        when(bindingRepository.save(any(JuziAgentBinding.class))).thenReturn(saved);

        JuziAgentBinding result = service.createOrUpdate(new JuziAgentBindingService.CreateOrUpdateCommand(
            "tb-1",
            "agent-1",
            "zhipuai-coding-plan",
            "glm-4.7",
            null,
            "desc"
        ));

        ArgumentCaptor<JuziAgentBinding> captor = ArgumentCaptor.forClass(JuziAgentBinding.class);
        verify(bindingRepository).save(captor.capture());
        assertEquals("agent-1", captor.getValue().getAgentId());
        assertEquals(JuziAgentBindingStatus.ENABLED, captor.getValue().getStatus());
        assertEquals("tb-1", result.getBindingId());
    }

    @Test
    void createOrUpdateUpdatesExistingBinding() {
        when(agentService.getById("agent-2")).thenReturn(new AiAgent());
        when(providerService.getSystemProvider("zhipuai-coding-plan")).thenReturn(null);
        when(modelService.getSystemModel("zhipuai-coding-plan", "glm-4.7")).thenReturn(null);

        JuziAgentBinding existing = new JuziAgentBinding();
        existing.setBindingId("tb-1");
        existing.setAgentId("agent-1");
        existing.setProviderCode("moonshot");
        existing.setModelCode("moonshot-v1-8k");
        when(bindingRepository.findByBindingId("tb-1")).thenReturn(Optional.of(existing));
        when(bindingRepository.update(any(JuziAgentBinding.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JuziAgentBinding result = service.createOrUpdate(new JuziAgentBindingService.CreateOrUpdateCommand(
            "tb-1",
            "agent-2",
            "zhipuai-coding-plan",
            "glm-4.7",
            JuziAgentBindingStatus.DISABLED,
            "updated"
        ));

        assertEquals("agent-2", result.getAgentId());
        assertEquals("zhipuai-coding-plan", result.getProviderCode());
        assertEquals("glm-4.7", result.getModelCode());
        assertEquals(JuziAgentBindingStatus.DISABLED, result.getStatus());
    }

    @Test
    void createOrUpdateThrowsWhenProviderMissing() {
        when(agentService.getById("agent-3")).thenReturn(new AiAgent());
        when(providerService.getSystemProvider("missing-provider")).thenThrow(new AiProviderNotFoundException("provider missing"));

        assertThrows(AiProviderNotFoundException.class, () -> service.createOrUpdate(new JuziAgentBindingService.CreateOrUpdateCommand(
            "tb-2",
            "agent-3",
            "missing-provider",
            "glm-4.7",
            null,
            "desc"
        )));
    }

    @Test
    void createOrUpdateThrowsWhenModelMissing() {
        when(agentService.getById("agent-4")).thenReturn(new AiAgent());
        when(providerService.getSystemProvider("zhipuai-coding-plan")).thenReturn(null);
        when(modelService.getSystemModel("zhipuai-coding-plan", "missing-model")).thenThrow(new AiModelNotFoundException("model missing"));

        assertThrows(AiModelNotFoundException.class, () -> service.createOrUpdate(new JuziAgentBindingService.CreateOrUpdateCommand(
            "tb-3",
            "agent-4",
            "zhipuai-coding-plan",
            "missing-model",
            null,
            "desc"
        )));
    }

    @Test
    void createOrUpdateThrowsWhenProviderModelPairMismatch() {
        when(agentService.getById("agent-5")).thenReturn(new AiAgent());
        when(providerService.getSystemProvider("zhipuai-coding-plan")).thenReturn(null);
        when(modelService.getSystemModel("zhipuai-coding-plan", "moonshot-v1-8k")).thenThrow(new AiModelNotFoundException("model missing for provider"));

        assertThrows(AiModelNotFoundException.class, () -> service.createOrUpdate(new JuziAgentBindingService.CreateOrUpdateCommand(
            "tb-4",
            "agent-5",
            "zhipuai-coding-plan",
            "moonshot-v1-8k",
            null,
            "desc"
        )));
    }

    @Test
    void findAllByCurrentTenantReturnsTenantScopedBindings() {
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-a");
        when(bindingRepository.findByTenantIdOrderByUpdatedTimeDesc("tenant-a")).thenReturn(List.of(new JuziAgentBinding()));

        List<JuziAgentBinding> result = service.findAllByCurrentTenant();

        assertEquals(1, result.size());
    }

    @Test
    void updateStatusReturnsEmptyWhenBindingMissing() {
        when(bindingRepository.findByBindingId("tb-1")).thenReturn(Optional.empty());

        Optional<JuziAgentBinding> result = service.updateStatus("tb-1", JuziAgentBindingStatus.DISABLED);

        assertTrue(result.isEmpty());
    }

    @Test
    void deleteIgnoresBlankTokenBindingId() {
        service.delete(" ");
        verify(bindingRepository, org.mockito.Mockito.never()).deleteByBindingId(any());
    }

    @Test
    void findEnabledByBindingIdReturnsEmptyForBlankInput() {
        Optional<JuziAgentBinding> result = service.findEnabledByBindingId(" ");
        assertFalse(result.isPresent());
    }
}
