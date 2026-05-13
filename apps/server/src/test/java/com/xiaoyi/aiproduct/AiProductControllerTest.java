package com.xiaoyi.aiproduct;

import com.xiaoyi.aiproduct.controller.AiProductController;
import com.xiaoyi.aiproduct.dto.AiProductResponse;
import com.xiaoyi.aiproduct.dto.CreateAiProductRequest;
import com.xiaoyi.aiproduct.dto.UpdateAiProductRequest;
import com.xiaoyi.aiproduct.entity.AiProduct;
import com.xiaoyi.aiproduct.enums.AiProductSource;
import com.xiaoyi.aiproduct.enums.AiProductStatus;
import com.xiaoyi.aiproduct.exception.AiProductConflictException;
import com.xiaoyi.aiproduct.exception.AiProductNotFoundException;
import com.xiaoyi.aiproduct.service.AiProductService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.security.authentication.Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

class AiProductControllerTest {
    @Mock
    private AiProductService aiProductService;
    @Mock
    private Authentication authentication;

    private AiProductController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new AiProductController(aiProductService);
    }

    @Test
    void createReturnsCreated() {
        CreateAiProductRequest request = new CreateAiProductRequest(
            "精华液",
            "补水保湿",
            null,
            null,
            null,
            new BigDecimal("299.00"),
            new BigDecimal("199.00"),
            "https://example.com/p/1",
            List.of("补水")
        );
        when(authentication.getAttributes()).thenReturn(java.util.Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("user-1");
        when(aiProductService.create("tenant-a", request, "alice")).thenReturn(buildProduct());

        HttpResponse<ApiResponse<AiProductResponse>> response = controller.create("tenant-a", request, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertEquals("精华液", response.body().getData().name());
        assertEquals("asset-1", response.body().getData().photoAssetId());
    }

    @Test
    void createReturnsConflictWhenDuplicate() {
        CreateAiProductRequest request = new CreateAiProductRequest(
            "精华液",
            "补水保湿",
            null,
            null,
            null,
            new BigDecimal("299.00"),
            new BigDecimal("199.00"),
            "https://example.com/p/1",
            List.of()
        );
        when(authentication.getAttributes()).thenReturn(java.util.Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("user-1");
        when(aiProductService.create("tenant-a", request, "alice")).thenThrow(new AiProductConflictException("商品名称和链接组合已存在"));

        HttpResponse<ApiResponse<AiProductResponse>> response = controller.create("tenant-a", request, authentication);

        assertEquals(HttpStatus.CONFLICT, response.getStatus());
        assertEquals(409, response.body().getCode());
    }

    @Test
    void listReturnsItems() {
        when(aiProductService.list(null, null)).thenReturn(List.of(buildProduct()));

        HttpResponse<ApiResponse<List<AiProductResponse>>> response = controller.list(Optional.empty(), Optional.empty());

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(1, response.body().getData().size());
    }

    @Test
    void detailReturnsNotFound() {
        when(aiProductService.detail("missing")).thenThrow(new AiProductNotFoundException("商品不存在"));

        HttpResponse<ApiResponse<AiProductResponse>> response = controller.detail("missing");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
    }

    @Test
    void updateReturnsOk() {
        UpdateAiProductRequest request = new UpdateAiProductRequest(
            "精华液",
            "补水保湿",
            null,
            null,
            null,
            new BigDecimal("299.00"),
            new BigDecimal("199.00"),
            "https://example.com/p/1",
            List.of()
        );
        when(authentication.getAttributes()).thenReturn(java.util.Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("user-1");
        when(aiProductService.update("tenant-a", "id-1", request, "alice")).thenReturn(buildProduct());

        HttpResponse<ApiResponse<AiProductResponse>> response = controller.update("tenant-a", "id-1", request, authentication);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("¥299", response.body().getData().pricing());
    }

    @Test
    void deleteReturnsOk() {
        when(authentication.getAttributes()).thenReturn(java.util.Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("user-1");

        HttpResponse<ApiResponse<Void>> response = controller.delete("tenant-a", "id-1", authentication);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertNull(response.body().getData());
    }

    private AiProduct buildProduct() {
        AiProduct product = new AiProduct();
        product.setId("id-1");
        product.setTenantId("tenant-a");
        product.setName("精华液");
        product.setDescription("补水保湿");
        product.setPhotoAssetId("asset-1");
        product.setPhotoUrl("https://cdn.example.com/p1.jpg");
        product.setPricingAmount(new BigDecimal("299.00"));
        product.setPriceRedlineAmount(new BigDecimal("199.00"));
        product.setProductLink("https://example.com/p/1");
        product.setCreatorName("tenant-a");
        product.setStatus(AiProductStatus.ACTIVE);
        product.setSource(AiProductSource.MANUAL);
        product.setUpdatedTime(LocalDateTime.of(2026, 4, 10, 12, 0, 0));
        return product;
    }
}
