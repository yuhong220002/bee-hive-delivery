package com.xiaoyi.asset;

import com.xiaoyi.asset.controller.ProductImageUploadController;
import com.xiaoyi.asset.dto.CreateProductImagePresignRequest;
import com.xiaoyi.asset.dto.ProductImagePresignResponse;
import com.xiaoyi.asset.service.ProductImageUploadService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.security.authentication.Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class ProductImageUploadControllerTest {

    @Mock
    private ProductImageUploadService productImageUploadService;
    @Mock
    private Authentication authentication;

    private ProductImageUploadController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new ProductImageUploadController(productImageUploadService);
        when(authentication.getAttributes()).thenReturn(Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("alice");
    }

    @Test
    void generatePresignedUrlShouldReturnOk() {
        CreateProductImagePresignRequest request = new CreateProductImagePresignRequest("image.jpg", "image/jpeg", 1024L);
        when(productImageUploadService.generatePresignedUrl("tenant-a", request, "alice"))
            .thenReturn(new ProductImagePresignResponse(
                "tenants/tenant-a/ai-products/draft/session-1/image.jpg",
                "https://cos.example.com/upload",
                Map.of("Content-Type", "image/jpeg"),
                1_000L,
                5_242_880L
            ));

        HttpResponse<ApiResponse<ProductImagePresignResponse>> response = controller.generatePresignedUrl("tenant-a", request, authentication);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("tenants/tenant-a/ai-products/draft/session-1/image.jpg", response.body().getData().objectKey());
    }

    @Test
    void generatePresignedUrlShouldReturnBadRequest() {
        CreateProductImagePresignRequest request = new CreateProductImagePresignRequest("image.jpg", "image/gif", 1024L);
        when(productImageUploadService.generatePresignedUrl("tenant-a", request, "alice"))
            .thenThrow(new IllegalArgumentException("图片类型不支持"));

        HttpResponse<ApiResponse<ProductImagePresignResponse>> response = controller.generatePresignedUrl("tenant-a", request, authentication);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
        assertEquals(400, response.body().getCode());
    }
}
