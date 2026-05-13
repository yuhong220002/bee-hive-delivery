package com.xiaoyi.asset;

import com.xiaoyi.asset.dto.CreateProductImagePresignRequest;
import com.xiaoyi.asset.dto.ProductImagePresignResponse;
import com.xiaoyi.asset.entity.ProductImageAsset;
import com.xiaoyi.asset.enums.ProductImageAssetStatus;
import com.xiaoyi.asset.repository.ProductImageAssetRepository;
import com.xiaoyi.asset.service.CosStorageService;
import com.xiaoyi.asset.service.ProductImageUploadService;
import com.xiaoyi.asset.service.StorageConfigService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.qcloud.cos.model.ObjectMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

class ProductImageUploadServiceTest {

    @Mock
    private StorageConfigService storageConfigService;
    @Mock
    private ProductImageAssetRepository productImageAssetRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private CosStorageService cosStorageService;

    private ProductImageUploadService productImageUploadService;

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
        productImageUploadService = new ProductImageUploadService(
            storageConfigService,
            productImageAssetRepository,
            tenantContextAccessor,
            cosStorageService
        );
    }

    @Test
    void generatePresignedUrlShouldReturnObjectKeyAndUrl() throws Exception {
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());
        when(cosStorageService.generateUploadUrl(any(), anyString(), anyString(), any()))
            .thenReturn(new URL("https://cos.example.com/upload"));

        ProductImagePresignResponse response = productImageUploadService.generatePresignedUrl(
            "tenant-a",
            new CreateProductImagePresignRequest("image 1.jpg", "image/jpeg", 1024L),
            "alice"
        );

        assertTrue(response.objectKey().startsWith("tenants/tenant-a/ai-products/draft/"));
        assertNotNull(response.uploadUrl());
        assertEquals("image/jpeg", response.headers().get("Content-Type"));
    }

    @Test
    void generatePresignedUrlShouldRejectUnsupportedMimeType() {
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            productImageUploadService.generatePresignedUrl(
                "tenant-a",
                new CreateProductImagePresignRequest("image.gif", "image/gif", 1024L),
                "alice"
            )
        );
        assertEquals("图片类型不支持", ex.getMessage());
    }

    @Test
    void generatePresignedUrlShouldRejectOversizedFile() {
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            productImageUploadService.generatePresignedUrl(
                "tenant-a",
                new CreateProductImagePresignRequest("big.jpg", "image/jpeg", 10_000_000L),
                "alice"
            )
        );
        assertEquals("图片大小超过限制", ex.getMessage());
    }

    @Test
    void verifyAndCreateBoundAssetShouldCreateBoundAsset() {
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(1024L);
        metadata.setContentType("image/jpeg");
        metadata.setETag("\"etag-1\"");
        when(cosStorageService.getObjectMetadata(any(), anyString())).thenReturn(metadata);
        when(productImageAssetRepository.save(any(ProductImageAsset.class))).thenAnswer(invocation -> {
            ProductImageAsset asset = invocation.getArgument(0);
            asset.setId("asset-1");
            return asset;
        });

        ProductImageAsset asset = productImageUploadService.verifyAndCreateBoundAsset(
            "tenant-a",
            "tenants/tenant-a/ai-products/draft/abc/image.jpg",
            "image.jpg",
            "product-1",
            "alice"
        );

        assertEquals("asset-1", asset.getId());
        assertEquals(ProductImageAssetStatus.BOUND, asset.getStatus());
        assertEquals("product-1", asset.getBoundProductId());
        assertEquals(1024L, asset.getFileSize());
        assertEquals("image/jpeg", asset.getMimeType());
    }

    @Test
    void verifyAndCreateBoundAssetShouldRejectIllegalTenantPrefix() {
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            productImageUploadService.verifyAndCreateBoundAsset(
                "tenant-a",
                "tenants/tenant-b/ai-products/draft/abc/image.jpg",
                "image.jpg",
                "product-1",
                "alice"
            )
        );
        assertEquals("上传对象前缀非法", ex.getMessage());
    }

    @Test
    void verifyAndCreateBoundAssetShouldThrowWhenObjectMissing() {
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());
        when(cosStorageService.getObjectMetadata(any(), anyString()))
            .thenThrow(new IllegalArgumentException("上传对象不存在"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            productImageUploadService.verifyAndCreateBoundAsset(
                "tenant-a",
                "tenants/tenant-a/ai-products/draft/abc/image.jpg",
                "image.jpg",
                "product-1",
                "alice"
            )
        );
        assertEquals("上传对象不存在", ex.getMessage());
    }

    @Test
    void verifyAndCreateBoundAssetShouldRejectOversizedFile() {
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(10_000_000L);
        metadata.setContentType("image/jpeg");
        when(cosStorageService.getObjectMetadata(any(), anyString())).thenReturn(metadata);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            productImageUploadService.verifyAndCreateBoundAsset(
                "tenant-a",
                "tenants/tenant-a/ai-products/draft/abc/image.jpg",
                "image.jpg",
                "product-1",
                "alice"
            )
        );
        assertEquals("图片大小超过限制", ex.getMessage());
    }

    @Test
    void verifyAndCreateBoundAssetShouldRejectUnsupportedMimeType() {
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(1024L);
        metadata.setContentType("image/gif");
        when(cosStorageService.getObjectMetadata(any(), anyString())).thenReturn(metadata);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            productImageUploadService.verifyAndCreateBoundAsset(
                "tenant-a",
                "tenants/tenant-a/ai-products/draft/abc/image.gif",
                "image.gif",
                "product-1",
                "alice"
            )
        );
        assertEquals("图片类型不支持", ex.getMessage());
    }

    @Test
    void bindAssetToProductShouldBindBoundAsset() {
        ProductImageAsset asset = buildAsset("tenants/tenant-a/ai-products/draft/session/image.jpg", ProductImageAssetStatus.BOUND, "product-1");
        asset.setId("asset-1");
        when(productImageAssetRepository.findByIdAndTenantId("asset-1", "tenant-a")).thenReturn(Optional.of(asset));
        when(productImageAssetRepository.update(any(ProductImageAsset.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductImageAsset bound = productImageUploadService.bindAssetToProduct("tenant-a", "asset-1", "product-1");

        assertEquals(ProductImageAssetStatus.BOUND, bound.getStatus());
        assertEquals("product-1", bound.getBoundProductId());
    }

    @Test
    void markAssetDeletedShouldRecordDeleteFailedStatus() {
        ProductImageAsset asset = buildAsset("tenants/tenant-a/ai-products/draft/session/image.jpg", ProductImageAssetStatus.BOUND, "product-1");
        asset.setId("asset-1");
        when(productImageAssetRepository.findByIdAndTenantId("asset-1", "tenant-a")).thenReturn(Optional.of(asset));
        when(storageConfigService.getRequiredProductImageConfig("tenant-a")).thenReturn(buildConfig());
        when(productImageAssetRepository.update(any(ProductImageAsset.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new IllegalStateException("删除COS对象失败"))
            .when(cosStorageService).deleteObject(any(), anyString());

        ProductImageAsset deleted = productImageUploadService.markAssetDeleted("tenant-a", "asset-1");

        assertEquals(ProductImageAssetStatus.DELETE_FAILED, deleted.getStatus());
        assertEquals("删除COS对象失败", deleted.getDeleteFailedReason());
    }

    private StorageConfigService.ProductImageCosConfig buildConfig() {
        return new StorageConfigService.ProductImageCosConfig(
            "tenant-a",
            "bucket-a",
            "ap-guangzhou",
            "https://cdn.example.com",
            "tenants",
            "secret-id",
            "secret-key",
            5_242_880L,
            List.of("image/jpeg", "image/png")
        );
    }

    private ProductImageAsset buildAsset(String objectKey, ProductImageAssetStatus status, String boundProductId) {
        ProductImageAsset asset = new ProductImageAsset();
        asset.setBizType("AI_PRODUCT_IMAGE");
        asset.setBucket("bucket-a");
        asset.setRegion("ap-guangzhou");
        asset.setObjectKey(objectKey);
        asset.setOriginalFilename("image.jpg");
        asset.setMimeType("image/jpeg");
        asset.setFileSize(1024L);
        asset.setAccessUrl("https://cdn.example.com/" + objectKey);
        asset.setStatus(status);
        asset.setBoundProductId(boundProductId);
        asset.setUploadedBy("alice");
        return asset;
    }
}
