package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.controller.AiReplyStyleController;
import com.xiaoyi.aimodel.dto.AiReplyStyleCreateRequest;
import com.xiaoyi.aimodel.dto.AiReplyStyleUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.exception.AiReplyStylePermissionDeniedException;
import com.xiaoyi.aimodel.service.AiReplyStyleService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiReplyStyleControllerTest {
    @Mock
    private AiReplyStyleService replyStyleService;

    private AiReplyStyleController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new AiReplyStyleController(replyStyleService);
    }

    @Test
    void createReturnsCreated() {
        AiReplyStyle replyStyle = buildReplyStyle();
        AiReplyStyleCreateRequest request = new AiReplyStyleCreateRequest(
            "professional",
            "专业",
            "请用专业语气回复",
            AiConfigCategory.SYS_PRESET,
            "desc"
        );
        when(replyStyleService.create("system", request)).thenReturn(replyStyle);

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.create("system", request);
        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertEquals("professional", response.body().getData().styleCode());
        assertEquals(AiConfigCategory.SYS_PRESET, response.body().getData().category());
    }

    @Test
    void createAllowsNullCategory() {
        AiReplyStyle replyStyle = buildReplyStyle();
        replyStyle.setCategory(null);
        AiReplyStyleCreateRequest request = new AiReplyStyleCreateRequest(
            "professional",
            "专业",
            "请用专业语气回复",
            null,
            "desc"
        );
        when(replyStyleService.create("system", request)).thenReturn(replyStyle);

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.create("system", request);

        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertEquals(null, response.body().getData().category());
    }

    @Test
    void listWithoutCategoryReturnsItems() {
        when(replyStyleService.list(null)).thenReturn(List.of(buildReplyStyle()));

        HttpResponse<ApiResponse<List<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>>> response = controller.list(
            Optional.empty(),
            HttpRequest.GET("/api/v1/ai/reply-styles")
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(1, response.body().getData().size());
        verify(replyStyleService).list(null);
    }

    @Test
    void listWithCategoryReturnsFilteredItems() {
        when(replyStyleService.list(AiConfigCategory.SYS_PRESET)).thenReturn(List.of(buildReplyStyle()));

        HttpResponse<ApiResponse<List<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>>> response = controller.list(
            Optional.of(AiConfigCategory.SYS_PRESET),
            HttpRequest.GET("/api/v1/ai/reply-styles?category=SYS_PRESET")
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(AiConfigCategory.SYS_PRESET, response.body().getData().getFirst().category());
        verify(replyStyleService).list(AiConfigCategory.SYS_PRESET);
    }

    @Test
    void listRejectsInvalidCategoryQuery() {
        HttpResponse<ApiResponse<List<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>>> response = controller.list(
            Optional.empty(),
            HttpRequest.GET("/api/v1/ai/reply-styles?category=NOT_EXISTS")
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
        assertEquals(400, response.body().getCode());
    }

    @Test
    void getByIdReturnsOk() {
        when(replyStyleService.getById("style-1")).thenReturn(buildReplyStyle());

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.getById("style-1");

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("style-1", response.body().getData().id());
    }

    @Test
    void updateReturnsOk() {
        AiReplyStyle replyStyle = buildReplyStyle();
        AiReplyStyleUpdateRequest request = new AiReplyStyleUpdateRequest(
            "更专业",
            "请使用更专业的语气",
            AiConfigCategory.SYS_PRESET,
            "updated"
        );
        when(replyStyleService.update("system", "style-1", request)).thenReturn(replyStyle);

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.update("system", "style-1", request);
        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(AiConfigCategory.SYS_PRESET, response.body().getData().category());
    }

    @Test
    void updateAcceptsNullCategory() {
        AiReplyStyle replyStyle = buildReplyStyle();
        replyStyle.setCategory(null);
        AiReplyStyleUpdateRequest request = new AiReplyStyleUpdateRequest(
            "更专业",
            "请使用更专业的语气",
            null,
            "updated"
        );
        when(replyStyleService.update("system", "style-1", request)).thenReturn(replyStyle);

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.update("system", "style-1", request);
        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(null, response.body().getData().category());
    }

    @Test
    void createForbiddenWhenNonSystem() {
        AiReplyStyleCreateRequest request = new AiReplyStyleCreateRequest(
            "professional",
            "专业",
            "请用专业语气回复",
            AiConfigCategory.SYS_PRESET,
            "desc"
        );
        when(replyStyleService.create("tenant-a", request)).thenThrow(new AiReplyStylePermissionDeniedException("forbidden"));

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.create("tenant-a", request);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatus());
    }

    @Test
    void updateForbiddenWhenNonSystem() {
        AiReplyStyleUpdateRequest request = new AiReplyStyleUpdateRequest(
            "更专业",
            "请使用更专业的语气",
            AiConfigCategory.SYS_PRESET,
            "updated"
        );
        when(replyStyleService.update("tenant-a", "style-1", request)).thenThrow(new AiReplyStylePermissionDeniedException("forbidden"));

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.update("tenant-a", "style-1", request);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatus());
    }

    @Test
    void updateStatusReturnsOk() {
        AiReplyStyle replyStyle = buildReplyStyle();
        replyStyle.setStatus(AiConfigStatus.DISABLED);
        when(replyStyleService.updateStatus("system", "style-1", AiConfigStatus.DISABLED)).thenReturn(replyStyle);

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.updateStatus(
            "system",
            "style-1",
            new AiStatusUpdateRequest(AiConfigStatus.DISABLED)
        );

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(AiConfigStatus.DISABLED, response.body().getData().status());
    }

    @Test
    void updateStatusForbiddenWhenNonSystem() {
        when(replyStyleService.updateStatus("tenant-a", "style-1", AiConfigStatus.DISABLED))
            .thenThrow(new AiReplyStylePermissionDeniedException("forbidden"));

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response = controller.updateStatus(
            "tenant-a",
            "style-1",
            new AiStatusUpdateRequest(AiConfigStatus.DISABLED)
        );

        assertEquals(HttpStatus.FORBIDDEN, response.getStatus());
    }

    @Test
    void updateRejectsBlankStylePrompt() {
        AiReplyStyleUpdateRequest request = new AiReplyStyleUpdateRequest(null, "   ", null, null);
        when(replyStyleService.update("system", "style-1", request))
            .thenThrow(new IllegalArgumentException("stylePrompt must not be blank"));

        HttpResponse<ApiResponse<com.xiaoyi.aimodel.dto.AiReplyStyleResponse>> response =
            controller.update("system", "style-1", request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
    }

    private AiReplyStyle buildReplyStyle() {
        AiReplyStyle replyStyle = new AiReplyStyle();
        replyStyle.setId("style-1");
        replyStyle.setTenantId("system");
        replyStyle.setStyleCode("professional");
        replyStyle.setStyleName("专业");
        replyStyle.setStylePrompt("请用专业语气回复");
        replyStyle.setCategory(AiConfigCategory.SYS_PRESET);
        replyStyle.setStatus(AiConfigStatus.ENABLED);
        return replyStyle;
    }
}
