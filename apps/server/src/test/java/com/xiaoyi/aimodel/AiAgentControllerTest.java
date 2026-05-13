package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.controller.AiAgentController;
import com.xiaoyi.aimodel.dto.AiAgentCreateRequest;
import com.xiaoyi.aimodel.dto.AiAgentUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.exception.AiAgentConflictException;
import com.xiaoyi.aimodel.exception.AiReplyStyleNotFoundException;
import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class AiAgentControllerTest {
    @Mock
    private AiAgentService agentService;

    private AiAgentController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new AiAgentController(agentService);
    }

    @Test
    void createReturnsCreated() {
        AiAgent agent = buildAgent();
        when(agentService.create(any())).thenReturn(agent);

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiAgentResponse>> response = controller.create(
            new AiAgentCreateRequest("a1", "客服Agent", "persona-1", null, "desc")
        );

        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertEquals("a1", response.body().getData().agentCode());
    }

    @Test
    void createReturnsReplyStyleIdWhenPresent() {
        AiAgent agent = buildAgent();
        agent.setReplyStyleId("style-1");
        when(agentService.create(any())).thenReturn(agent);

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiAgentResponse>> response = controller.create(
            new AiAgentCreateRequest("a1", "客服Agent", "persona-1", "style-1", "desc")
        );

        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertEquals("style-1", response.body().getData().replyStyleId());
    }

    @Test
    void createReturnsConflict() {
        when(agentService.create(any())).thenThrow(new AiAgentConflictException("exists"));
        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiAgentResponse>> response = controller.create(
            new AiAgentCreateRequest("a1", "客服Agent", "persona-1", null, "desc")
        );
        assertEquals(HttpStatus.CONFLICT, response.getStatus());
    }

    @Test
    void updateReturnsBadRequestWhenClearAndReplyStyleBothProvided() {
        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiAgentResponse>> response = controller.update(
            "agent-1",
            new AiAgentUpdateRequest("客服Agent", null, "style-1", true, "desc")
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
    }

    @Test
    void updateReturnsOkWhenClearReplyStyleRequested() {
        AiAgent agent = buildAgent();
        agent.setReplyStyleId(null);
        when(agentService.update(any(), any())).thenReturn(agent);

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiAgentResponse>> response = controller.update(
            "agent-1",
            new AiAgentUpdateRequest("客服Agent", null, null, true, "desc")
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(null, response.body().getData().replyStyleId());
    }

    @Test
    void updateReturnsBadRequestWhenReplyStyleIdInvalid() {
        when(agentService.update(any(), any())).thenThrow(new AiReplyStyleNotFoundException("Reply style not found: missing-style"));

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiAgentResponse>> response = controller.update(
            "agent-1",
            new AiAgentUpdateRequest("客服Agent", null, "missing-style", false, "desc")
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
    }

    @Test
    void updateStatusReturnsOk() {
        when(agentService.updateStatus("agent-1", AiConfigStatus.DISABLED)).thenReturn(buildAgent());
        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiAgentResponse>> response = controller.updateStatus(
            "agent-1",
            new AiStatusUpdateRequest(AiConfigStatus.DISABLED)
        );
        assertEquals(HttpStatus.OK, response.getStatus());
    }

    private AiAgent buildAgent() {
        AiAgent agent = new AiAgent();
        agent.setId("agent-1");
        agent.setTenantId("tenant-a");
        agent.setAgentCode("a1");
        agent.setAgentName("客服Agent");
        agent.setPersonaId("persona-1");
        agent.setReplyStyleId(null);
        agent.setStatus(AiConfigStatus.ENABLED);
        return agent;
    }
}
