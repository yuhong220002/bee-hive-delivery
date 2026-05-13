package com.xiaoyi.juzi;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.aimodel.exception.AiProviderNotFoundException;
import com.xiaoyi.juzi.controller.JuziAgentBindingController;
import com.xiaoyi.juzi.dto.JuziAgentBindingStatusUpdateRequest;
import com.xiaoyi.juzi.dto.JuziAgentBindingUpsertRequest;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziAgentBindingStatus;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JuziAgentBindingControllerTest {

    @Mock
    private JuziAgentBindingService bindingService;

    private JuziAgentBindingController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new JuziAgentBindingController(bindingService);
    }

    @Test
    void listReturnsBindingResponses() {
        when(bindingService.findAllByCurrentTenant()).thenReturn(List.of(buildBinding()));

        HttpResponse<ApiResponse<List<com.xiaoyi.juzi.dto.JuziAgentBindingResponse>>> response = controller.list();

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(1, response.body().getData().size());
        assertEquals("tb-1", response.body().getData().get(0).bindingId());
    }

    @Test
    void upsertReturnsUpdatedBinding() {
        when(bindingService.createOrUpdate(any())).thenReturn(buildBinding());

        HttpResponse<ApiResponse<com.xiaoyi.juzi.dto.JuziAgentBindingResponse>> response = controller.upsert(
            "tb-1",
            new JuziAgentBindingUpsertRequest("agent-1", "zhipuai-coding-plan", "glm-4.7", "desc")
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("agent-1", response.body().getData().agentId());
    }

    @Test
    void upsertReturnsNotFoundForInvalidProvider() {
        when(bindingService.createOrUpdate(any())).thenThrow(new AiProviderNotFoundException("provider missing"));

        HttpResponse<ApiResponse<com.xiaoyi.juzi.dto.JuziAgentBindingResponse>> response = controller.upsert(
            "tb-1",
            new JuziAgentBindingUpsertRequest("agent-1", "missing-provider", "glm-4.7", "desc")
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void updateStatusReturnsNotFoundBusinessCodeWhenBindingMissing() {
        when(bindingService.updateStatus("tb-1", JuziAgentBindingStatus.DISABLED)).thenReturn(Optional.empty());

        HttpResponse<ApiResponse<com.xiaoyi.juzi.dto.JuziAgentBindingResponse>> response = controller.updateStatus(
            "tb-1",
            new JuziAgentBindingStatusUpdateRequest(JuziAgentBindingStatus.DISABLED)
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void deleteReturnsSuccessResponse() {
        HttpResponse<ApiResponse<Void>> response = controller.delete("tb-1");

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(0, response.body().getCode());
        assertNull(response.body().getData());
        verify(bindingService).delete("tb-1");
    }

    private JuziAgentBinding buildBinding() {
        JuziAgentBinding binding = new JuziAgentBinding();
        binding.setId("binding-1");
        binding.setTenantId("tenant-a");
        binding.setBindingId("tb-1");
        binding.setAgentId("agent-1");
        binding.setProviderCode("zhipuai-coding-plan");
        binding.setModelCode("glm-4.7");
        binding.setStatus(JuziAgentBindingStatus.ENABLED);
        binding.setDescription("desc");
        return binding;
    }
}
