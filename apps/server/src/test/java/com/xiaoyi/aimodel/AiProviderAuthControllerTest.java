package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.controller.AiProviderAuthController;
import com.xiaoyi.aimodel.dto.AiProviderAuthCreateRequest;
import com.xiaoyi.aimodel.dto.AiProviderAuthResponse;
import com.xiaoyi.aimodel.dto.AiProviderAuthUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiProviderAuthConflictException;
import com.xiaoyi.aimodel.service.AiProviderAuthService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class AiProviderAuthControllerTest {

    @Mock
    private AiProviderAuthService providerAuthService;

    private AiProviderAuthController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new AiProviderAuthController(providerAuthService);
    }

    @Test
    void list_shouldReturnMaskedList() {
        List<AiProviderAuthResponse> mockList = List.of(
            new AiProviderAuthResponse("id1", "system", "openai", AiProviderAuthType.API_KEY, "abcd", AiConfigStatus.ENABLED, "desc", null, null)
        );
        when(providerAuthService.listMasked("system")).thenReturn(mockList);

        ApiResponse<List<AiProviderAuthResponse>> response = controller.list("system");

        assertEquals(0, response.getCode());
        assertEquals(1, response.getData().size());
        assertEquals("abcd", response.getData().get(0).authPayloadMasked());
    }

    @Test
    void create_shouldReturn201OnSuccess() {
        AiProviderAuth mockAuth = new AiProviderAuth();
        mockAuth.setId("auth-1");
        mockAuth.setTenantId("system");
        mockAuth.setProviderCode("openai");
        mockAuth.setAuthType(AiProviderAuthType.API_KEY);
        mockAuth.setAuthPayload("sk-1234567890abcd");
        mockAuth.setStatus(AiConfigStatus.ENABLED);
        mockAuth.setDescription("test");
        mockAuth.setCreatedTime(LocalDateTime.now());
        mockAuth.setUpdatedTime(LocalDateTime.now());

        when(providerAuthService.create(eq("system"), any(AiProviderAuthCreateRequest.class))).thenReturn(mockAuth);

        HttpResponse<ApiResponse<AiProviderAuthResponse>> response = controller.create("system",
            new AiProviderAuthCreateRequest("openai", AiProviderAuthType.API_KEY, "sk-xxx", null));

        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertEquals(0, response.body().getCode());
        assertEquals("openai", response.body().getData().providerCode());
        assertEquals("****abcd", response.body().getData().authPayloadMasked());
    }

    @Test
    void create_shouldReturn409OnConflict() {
        when(providerAuthService.create(eq("system"), any(AiProviderAuthCreateRequest.class)))
            .thenThrow(new AiProviderAuthConflictException("duplicate"));

        HttpResponse<ApiResponse<AiProviderAuthResponse>> response = controller.create("system",
            new AiProviderAuthCreateRequest("openai", AiProviderAuthType.API_KEY, "sk-xxx", null));

        assertEquals(HttpStatus.CONFLICT, response.getStatus());
        assertEquals(409, response.body().getCode());
    }

    @Test
    void create_shouldReturn403OnPermissionDenied() {
        when(providerAuthService.create(eq("tenant-a"), any(AiProviderAuthCreateRequest.class)))
            .thenThrow(new AiPermissionDeniedException("denied"));

        HttpResponse<ApiResponse<AiProviderAuthResponse>> response = controller.create("tenant-a",
            new AiProviderAuthCreateRequest("openai", AiProviderAuthType.API_KEY, "sk-xxx", null));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatus());
        assertEquals(403, response.body().getCode());
    }

    @Test
    void update_shouldReturn200OnSuccess() {
        AiProviderAuth mockAuth = new AiProviderAuth();
        mockAuth.setId("auth-1");
        mockAuth.setTenantId("system");
        mockAuth.setProviderCode("openai");
        mockAuth.setAuthType(AiProviderAuthType.API_KEY);
        mockAuth.setAuthPayload("sk-1234567890abcd");
        mockAuth.setStatus(AiConfigStatus.ENABLED);
        mockAuth.setDescription("test");
        mockAuth.setCreatedTime(LocalDateTime.now());
        mockAuth.setUpdatedTime(LocalDateTime.now());

        when(providerAuthService.update(eq("system"), eq("auth-1"), any(AiProviderAuthUpdateRequest.class)))
            .thenReturn(mockAuth);

        HttpResponse<ApiResponse<AiProviderAuthResponse>> response = controller.update("system", "auth-1",
            new AiProviderAuthUpdateRequest("new-key", null));

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("****abcd", response.body().getData().authPayloadMasked());
    }

    @Test
    void updateStatus_shouldReturn200OnSuccess() {
        AiProviderAuth mockAuth = new AiProviderAuth();
        mockAuth.setId("auth-1");
        mockAuth.setTenantId("system");
        mockAuth.setProviderCode("openai");
        mockAuth.setAuthType(AiProviderAuthType.API_KEY);
        mockAuth.setAuthPayload("sk-1234567890abcd");
        mockAuth.setStatus(AiConfigStatus.DISABLED);
        mockAuth.setDescription("test");
        mockAuth.setCreatedTime(LocalDateTime.now());
        mockAuth.setUpdatedTime(LocalDateTime.now());

        when(providerAuthService.updateStatus("system", "auth-1", AiConfigStatus.DISABLED)).thenReturn(mockAuth);

        HttpResponse<ApiResponse<AiProviderAuthResponse>> response = controller.updateStatus("system", "auth-1",
            new AiStatusUpdateRequest(AiConfigStatus.DISABLED));

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(AiConfigStatus.DISABLED, response.body().getData().status());
    }

    @Test
    void toResponse_shouldMaskPayloadCorrectly() {
        // Case A: long payload → "****" + last 4 chars
        AiProviderAuth longPayloadAuth = new AiProviderAuth();
        longPayloadAuth.setId("id1");
        longPayloadAuth.setTenantId("system");
        longPayloadAuth.setProviderCode("openai");
        longPayloadAuth.setAuthType(AiProviderAuthType.API_KEY);
        longPayloadAuth.setAuthPayload("sk-1234567890abcd");
        longPayloadAuth.setStatus(AiConfigStatus.ENABLED);
        longPayloadAuth.setCreatedTime(LocalDateTime.now());
        longPayloadAuth.setUpdatedTime(LocalDateTime.now());
        when(providerAuthService.update(eq("system"), eq("id1"), any())).thenReturn(longPayloadAuth);
        HttpResponse<ApiResponse<AiProviderAuthResponse>> respA = controller.update("system", "id1",
            new AiProviderAuthUpdateRequest("x", null));
        assertEquals("****abcd", respA.body().getData().authPayloadMasked());

        // Case B: short payload (≤4 chars) → "****"
        AiProviderAuth shortPayloadAuth = new AiProviderAuth();
        shortPayloadAuth.setId("id2");
        shortPayloadAuth.setTenantId("system");
        shortPayloadAuth.setProviderCode("openai");
        shortPayloadAuth.setAuthType(AiProviderAuthType.API_KEY);
        shortPayloadAuth.setAuthPayload("ab");
        shortPayloadAuth.setStatus(AiConfigStatus.ENABLED);
        shortPayloadAuth.setCreatedTime(LocalDateTime.now());
        shortPayloadAuth.setUpdatedTime(LocalDateTime.now());
        when(providerAuthService.update(eq("system"), eq("id2"), any())).thenReturn(shortPayloadAuth);
        HttpResponse<ApiResponse<AiProviderAuthResponse>> respB = controller.update("system", "id2",
            new AiProviderAuthUpdateRequest("x", null));
        assertEquals("****", respB.body().getData().authPayloadMasked());

        // Case C: null payload → null
        AiProviderAuth nullPayloadAuth = new AiProviderAuth();
        nullPayloadAuth.setId("id3");
        nullPayloadAuth.setTenantId("system");
        nullPayloadAuth.setProviderCode("openai");
        nullPayloadAuth.setAuthType(AiProviderAuthType.API_KEY);
        nullPayloadAuth.setAuthPayload(null);
        nullPayloadAuth.setStatus(AiConfigStatus.ENABLED);
        nullPayloadAuth.setCreatedTime(LocalDateTime.now());
        nullPayloadAuth.setUpdatedTime(LocalDateTime.now());
        when(providerAuthService.update(eq("system"), eq("id3"), any())).thenReturn(nullPayloadAuth);
        HttpResponse<ApiResponse<AiProviderAuthResponse>> respC = controller.update("system", "id3",
            new AiProviderAuthUpdateRequest("x", null));
        assertNull(respC.body().getData().authPayloadMasked());
    }
}
