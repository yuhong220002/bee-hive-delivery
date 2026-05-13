package com.xiaoyi.aiproduct;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.asset.entity.ProductImageAsset;
import com.xiaoyi.asset.enums.ProductImageAssetStatus;
import com.xiaoyi.asset.service.ProductImageUploadService;
import com.xiaoyi.aiproduct.dto.CreateAiProductRequest;
import com.xiaoyi.aiproduct.dto.UpdateAiProductRequest;
import com.xiaoyi.aiproduct.entity.AiProduct;
import com.xiaoyi.aiproduct.exception.AiProductConflictException;
import com.xiaoyi.aiproduct.exception.AiProductNotFoundException;
import com.xiaoyi.aiproduct.repository.AiProductRepository;
import com.xiaoyi.aiproduct.service.AiProductService;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiProductServiceTest {
    @Mock
    private AiProductRepository aiProductRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private AuditService auditService;
    @Mock
    private ProductImageUploadService productImageUploadService;

    private AiProductService aiProductService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                @SuppressWarnings("unchecked")
                Supplier<Object> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(1);
            runnable.run();
            return null;
        }).when(tenantContextAccessor).withTenantId(anyString(), any(Runnable.class));
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-a");
        aiProductService = new AiProductService(
            aiProductRepository,
            tenantContextAccessor,
            auditService,
            new ObjectMapper(),
            productImageUploadService
        );
    }

    @Test
    void createShouldSaveSuccessfully() {
        CreateAiProductRequest request = new CreateAiProductRequest(
            "精华液",
            "补水保湿",
            null,
            null,
            null,
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of("补水", "保湿")
        );
        when(aiProductRepository.existsByTenantIdAndNameAndProductLink("tenant-a", "精华液", "https://example.com/p/1"))
            .thenReturn(false);
        when(aiProductRepository.save(any(AiProduct.class))).thenAnswer(invocation -> {
            AiProduct product = invocation.getArgument(0);
            product.setId("id-1");
            product.setUpdatedTime(LocalDateTime.of(2026, 4, 10, 10, 0));
            return product;
        });

        AiProduct result = aiProductService.create("tenant-a", request, "alice");

        assertEquals("id-1", result.getId());
        assertEquals(null, result.getPhotoAssetId());
        assertEquals("alice", result.getCreatorName());
        assertTrue(result.getTriggerKeywords().contains("补水"));
        verify(auditService).record(eq("alice"), eq("USER"), any(), anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void createShouldVerifyAndBindAssetViaObjectKey() {
        CreateAiProductRequest request = new CreateAiProductRequest(
            "精华液",
            "补水保湿",
            "tenants/tenant-a/ai-products/draft/abc/image.jpg",
            "image.jpg",
            null,
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of("补水")
        );
        when(aiProductRepository.existsByTenantIdAndNameAndProductLink("tenant-a", "精华液", "https://example.com/p/1"))
            .thenReturn(false);
        when(aiProductRepository.save(any(AiProduct.class))).thenAnswer(invocation -> {
            AiProduct product = invocation.getArgument(0);
            product.setId("id-1");
            return product;
        });
        when(aiProductRepository.update(any(AiProduct.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(productImageUploadService.verifyAndCreateBoundAsset(
            eq("tenant-a"),
            eq("tenants/tenant-a/ai-products/draft/abc/image.jpg"),
            eq("image.jpg"),
            eq("id-1"),
            eq("alice")
        )).thenReturn(buildAsset("asset-1", ProductImageAssetStatus.BOUND, "id-1"));

        AiProduct result = aiProductService.create("tenant-a", request, "alice");

        assertEquals("asset-1", result.getPhotoAssetId());
        assertEquals("https://cdn.example.com/p1.jpg", result.getPhotoUrl());
    }

    @Test
    void createShouldThrowWhenDuplicate() {
        CreateAiProductRequest request = new CreateAiProductRequest(
            "精华液",
            "补水保湿",
            null, null, null,
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of()
        );
        when(aiProductRepository.existsByTenantIdAndNameAndProductLink("tenant-a", "精华液", "https://example.com/p/1"))
            .thenReturn(true);

        assertThrows(AiProductConflictException.class, () -> aiProductService.create("tenant-a", request));
    }

    @Test
    void createShouldFallbackCreatorToSystemWhenOperatorMissing() {
        CreateAiProductRequest request = new CreateAiProductRequest(
            "精华液",
            "补水保湿",
            null, null, null,
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of()
        );
        when(aiProductRepository.existsByTenantIdAndNameAndProductLink("tenant-a", "精华液", "https://example.com/p/1"))
            .thenReturn(false);
        when(aiProductRepository.save(any(AiProduct.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiProduct result = aiProductService.create("tenant-a", request);

        assertEquals("system", result.getCreatorName());
        verify(auditService).record(eq("system"), eq("USER"), any(), anyString(), nullable(String.class), anyString(), any(), any());
    }

    @Test
    void updateShouldRecordOperatorAuditWithNewImage() {
        AiProduct existing = buildProduct();
        existing.setPhotoAssetId("old-asset");
        existing.setPhotoUrl("https://cdn.example.com/old.jpg");
        when(aiProductRepository.findByIdAndTenantId("id-1", "tenant-a")).thenReturn(Optional.of(existing));
        when(aiProductRepository.existsDuplicateExcludingId("tenant-a", "精华液", "https://example.com/p/1", "id-1"))
            .thenReturn(false);
        when(aiProductRepository.update(any(AiProduct.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UpdateAiProductRequest request = new UpdateAiProductRequest(
            "精华液",
            "补水保湿",
            null,
            "tenants/tenant-a/ai-products/draft/abc/new.jpg",
            "new.jpg",
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of()
        );
        when(productImageUploadService.verifyAndCreateBoundAsset(
            eq("tenant-a"),
            eq("tenants/tenant-a/ai-products/draft/abc/new.jpg"),
            eq("new.jpg"),
            eq("id-1"),
            eq("alice")
        )).thenReturn(buildAsset("asset-new", ProductImageAssetStatus.BOUND, "id-1"));
        when(productImageUploadService.markAssetDeleted("tenant-a", "old-asset"))
            .thenReturn(buildAsset("old-asset", ProductImageAssetStatus.DELETED, null));

        aiProductService.update("tenant-a", "id-1", request, "alice");

        verify(auditService).record(eq("alice"), eq("USER"), eq(com.xiaoyi.audit.enums.AuditAction.UPDATE), eq("AI_PRODUCT"), eq("id-1"), eq("SUCCESS"), any(), any());
    }

    @Test
    void updateShouldKeepExistingImageWhenOnlyPhotoAssetIdProvided() {
        AiProduct existing = buildProduct();
        existing.setPhotoAssetId("asset-1");
        existing.setPhotoUrl("https://cdn.example.com/p1.jpg");
        when(aiProductRepository.findByIdAndTenantId("id-1", "tenant-a")).thenReturn(Optional.of(existing));
        when(aiProductRepository.existsDuplicateExcludingId("tenant-a", "精华液", "https://example.com/p/1", "id-1"))
            .thenReturn(false);
        when(aiProductRepository.update(any(AiProduct.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(productImageUploadService.getRequiredAsset("tenant-a", "asset-1"))
            .thenReturn(buildAsset("asset-1", ProductImageAssetStatus.BOUND, "id-1"));
        UpdateAiProductRequest request = new UpdateAiProductRequest(
            "精华液",
            "补水保湿",
            "asset-1",
            null, null,
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of()
        );

        AiProduct result = aiProductService.update("tenant-a", "id-1", request, "alice");

        assertEquals("asset-1", result.getPhotoAssetId());
        assertEquals("https://cdn.example.com/p1.jpg", result.getPhotoUrl());
    }

    @Test
    void updateShouldRejectMismatchedPhotoAssetId() {
        AiProduct existing = buildProduct();
        existing.setPhotoAssetId("asset-1");
        existing.setPhotoUrl("https://cdn.example.com/p1.jpg");
        when(aiProductRepository.findByIdAndTenantId("id-1", "tenant-a")).thenReturn(Optional.of(existing));
        when(aiProductRepository.existsDuplicateExcludingId("tenant-a", "精华液", "https://example.com/p/1", "id-1"))
            .thenReturn(false);
        UpdateAiProductRequest request = new UpdateAiProductRequest(
            "精华液",
            "补水保湿",
            "asset-2",
            null, null,
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of()
        );

        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class,
            () -> aiProductService.update("tenant-a", "id-1", request, "alice")
        );

        assertEquals("photoAssetId与当前商品绑定图片不一致", ex.getMessage());
        verify(productImageUploadService, never()).markAssetDeleted(anyString(), anyString());
    }

    @Test
    void updateShouldRemoveImageWhenNoAssetIdNoObjectKey() {
        AiProduct existing = buildProduct();
        existing.setPhotoAssetId("old-asset");
        existing.setPhotoUrl("https://cdn.example.com/old.jpg");
        when(aiProductRepository.findByIdAndTenantId("id-1", "tenant-a")).thenReturn(Optional.of(existing));
        when(aiProductRepository.existsDuplicateExcludingId("tenant-a", "精华液", "https://example.com/p/1", "id-1"))
            .thenReturn(false);
        when(aiProductRepository.update(any(AiProduct.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UpdateAiProductRequest request = new UpdateAiProductRequest(
            "精华液",
            "补水保湿",
            null, null, null,
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of()
        );
        when(productImageUploadService.markAssetDeleted("tenant-a", "old-asset"))
            .thenReturn(buildAsset("old-asset", ProductImageAssetStatus.DELETED, null));

        AiProduct result = aiProductService.update("tenant-a", "id-1", request, "alice");

        assertEquals(null, result.getPhotoAssetId());
        assertEquals(null, result.getPhotoUrl());
    }

    @Test
    void deleteShouldRecordOperatorAudit() {
        AiProduct product = buildProduct();
        product.setPhotoAssetId("asset-1");
        when(aiProductRepository.findByIdAndTenantId("id-1", "tenant-a")).thenReturn(Optional.of(product));
        when(productImageUploadService.markAssetDeleted("tenant-a", "asset-1"))
            .thenReturn(buildAsset("asset-1", ProductImageAssetStatus.DELETED, null));

        aiProductService.delete("tenant-a", "id-1", "alice");

        verify(auditService).record(eq("alice"), eq("USER"), eq(com.xiaoyi.audit.enums.AuditAction.DELETE), eq("AI_PRODUCT"), eq("id-1"), eq("SUCCESS"), any(), any());
    }

    @Test
    void deleteShouldContinueWhenAssetDeleteFailed() {
        AiProduct product = buildProduct();
        product.setPhotoAssetId("asset-1");
        when(aiProductRepository.findByIdAndTenantId("id-1", "tenant-a")).thenReturn(Optional.of(product));
        when(productImageUploadService.markAssetDeleted("tenant-a", "asset-1"))
            .thenReturn(buildAsset("asset-1", ProductImageAssetStatus.DELETE_FAILED, null));

        aiProductService.delete("tenant-a", "id-1", "alice");

        verify(productImageUploadService).markAssetDeleted("tenant-a", "asset-1");
        verify(auditService).record(eq("alice"), eq("USER"), eq(com.xiaoyi.audit.enums.AuditAction.DELETE), eq("AI_PRODUCT"), eq("id-1"), eq("SUCCESS"), any(), any());
    }

    @Test
    void updateShouldRejectHigherRedline() {
        AiProduct existing = buildProduct();
        when(aiProductRepository.findByIdAndTenantId("id-1", "tenant-a")).thenReturn(Optional.of(existing));
        when(aiProductRepository.existsDuplicateExcludingId("tenant-a", "精华液", "https://example.com/p/1", "id-1"))
            .thenReturn(false);
        UpdateAiProductRequest request = new UpdateAiProductRequest(
            "精华液",
            "补水保湿",
            null, null, null,
            new BigDecimal("199"),
            new BigDecimal("299"),
            "https://example.com/p/1",
            List.of()
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> aiProductService.update("tenant-a", "id-1", request));

        assertEquals("价格红线不能高于定价", ex.getMessage());
        verify(aiProductRepository, never()).update(any(AiProduct.class));
    }

    @Test
    void deleteShouldThrowWhenNotFound() {
        when(aiProductRepository.findByIdAndTenantId("missing", "tenant-a")).thenReturn(Optional.empty());

        assertThrows(AiProductNotFoundException.class, () -> aiProductService.delete("tenant-a", "missing"));
    }

    @Test
    void listShouldUseSearchWhenKeywordPresent() {
        when(aiProductRepository.search("tenant-a", "精华", null)).thenReturn(List.of(buildProduct()));

        List<AiProduct> result = aiProductService.list("精华", null);

        assertEquals(1, result.size());
    }

    private AiProduct buildProduct() {
        AiProduct product = new AiProduct();
        product.setId("id-1");
        product.setTenantId("tenant-a");
        product.setName("精华液");
        product.setDescription("补水保湿");
        product.setPricingAmount(new BigDecimal("299"));
        product.setPriceRedlineAmount(new BigDecimal("199"));
        product.setProductLink("https://example.com/p/1");
        product.setCreatorName("tenant-a");
        product.setUpdatedTime(LocalDateTime.of(2026, 4, 10, 10, 0));
        return product;
    }

    private ProductImageAsset buildAsset(String assetId, ProductImageAssetStatus status, String boundProductId) {
        ProductImageAsset asset = new ProductImageAsset();
        asset.setId(assetId);
        asset.setTenantId("tenant-a");
        asset.setStatus(status);
        asset.setBoundProductId(boundProductId);
        asset.setAccessUrl("https://cdn.example.com/p1.jpg");
        asset.setObjectKey("tenants/tenant-a/ai-products/draft/session/image.jpg");
        asset.setBucket("bucket-a");
        asset.setRegion("ap-guangzhou");
        asset.setOriginalFilename("image.jpg");
        asset.setMimeType("image/jpeg");
        asset.setFileSize(1024L);
        asset.setUploadedBy("alice");
        asset.setBizType("AI_PRODUCT_IMAGE");
        return asset;
    }
}
