package com.xiaoyi.asset.service;

import com.github.f4b6a3.ulid.UlidCreator;
import com.qcloud.cos.model.ObjectMetadata;
import com.xiaoyi.asset.dto.CreateProductImagePresignRequest;
import com.xiaoyi.asset.dto.ProductImageAssetResponse;
import com.xiaoyi.asset.dto.ProductImagePresignResponse;
import com.xiaoyi.asset.entity.ProductImageAsset;
import com.xiaoyi.asset.enums.ProductImageAssetStatus;
import com.xiaoyi.asset.repository.ProductImageAssetRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class ProductImageUploadService {
    public static final String BIZ_TYPE = "AI_PRODUCT_IMAGE";
    private static final long PRESIGN_EXPIRE_SECONDS = 300;

    private final StorageConfigService storageConfigService;
    private final ProductImageAssetRepository productImageAssetRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final CosStorageService cosStorageService;

    /**
     * 生成无状态预签名 URL。服务端不存储任何 session。
     * Presigned URL 本身是密码学签名的、有时限的、scope 锁定的授权令牌。
     */
    public ProductImagePresignResponse generatePresignedUrl(
        String tenantId,
        CreateProductImagePresignRequest request,
        String operatorName
    ) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            StorageConfigService.ProductImageCosConfig config = storageConfigService.getRequiredProductImageConfig(tenantId);
            validateUploadRequest(config, request);

            String draftId = UlidCreator.getUlid().toString();
            String objectKey = buildObjectKey(config.basePath(), tenantId, draftId, request.filename());
            Instant expireAt = Instant.now().plusSeconds(PRESIGN_EXPIRE_SECONDS);

            return new ProductImagePresignResponse(
                objectKey,
                cosStorageService.generateUploadUrl(config, objectKey, request.contentType().trim(), expireAt).toString(),
                Map.of("Content-Type", request.contentType().trim()),
                expireAt.toEpochMilli(),
                config.maxFileSize()
            );
        });
    }

    /**
     * 商品保存时，验证 COS 对象存在性并创建 BOUND 状态的图片资产。
     * 在同一事务内由 AiProductService 调用。
     */
    @Transactional
    public ProductImageAsset verifyAndCreateBoundAsset(
        String tenantId,
        String objectKey,
        String originalFilename,
        String productId,
        String operatorName
    ) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            StorageConfigService.ProductImageCosConfig config = storageConfigService.getRequiredProductImageConfig(tenantId);

            // 校验 objectKey 前缀属于当前租户
            String tenantPrefix = buildTenantPrefix(config.basePath(), tenantId);
            if (!objectKey.startsWith(tenantPrefix)) {
                throw new IllegalArgumentException("上传对象前缀非法");
            }

            // HEAD 请求验证对象存在，获取实际元数据
            ObjectMetadata metadata = cosStorageService.getObjectMetadata(config, objectKey);
            long actualSize = metadata.getContentLength();
            String actualContentType = metadata.getContentType();

            // 校验文件大小
            if (actualSize > config.maxFileSize()) {
                throw new IllegalArgumentException("图片大小超过限制");
            }

            // 校验 MIME 类型
            String normalizedContentType = actualContentType != null ? actualContentType.split(";")[0].trim() : "";
            if (!config.allowedMimeTypes().contains(normalizedContentType)) {
                throw new IllegalArgumentException("图片类型不支持");
            }

            // 创建 BOUND 状态资产
            ProductImageAsset asset = new ProductImageAsset();
            asset.setBizType(BIZ_TYPE);
            asset.setBucket(config.bucket());
            asset.setRegion(config.region());
            asset.setObjectKey(objectKey);
            asset.setOriginalFilename(originalFilename != null ? originalFilename.trim() : "unknown");
            asset.setMimeType(normalizedContentType);
            asset.setFileSize(actualSize);
            asset.setEtag(normalizeEtag(null, metadata.getETag()));
            asset.setAccessUrl(buildAccessUrl(config.domain(), objectKey));
            asset.setStatus(ProductImageAssetStatus.BOUND);
            asset.setBoundProductId(productId);
            asset.setUploadedBy(resolveOperatorName(operatorName));
            asset.setDeleteFailedReason(null);
            asset.setDeleteFailedTime(null);

            return productImageAssetRepository.save(asset);
        });
    }

    @Transactional
    public ProductImageAsset bindAssetToProduct(String tenantId, String assetId, String productId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            ProductImageAsset asset = getRequiredAsset(tenantId, assetId);
            if (asset.getStatus() != ProductImageAssetStatus.BOUND) {
                throw new IllegalArgumentException("图片资产状态不允许绑定商品");
            }
            if (asset.getBoundProductId() != null
                && !asset.getBoundProductId().equals(productId)) {
                throw new IllegalArgumentException("图片资产已绑定其他商品");
            }
            asset.setBoundProductId(productId);
            asset.setDeleteFailedReason(null);
            asset.setDeleteFailedTime(null);
            return productImageAssetRepository.update(asset);
        });
    }

    @Transactional
    public ProductImageAsset markAssetDeleted(String tenantId, String assetId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            ProductImageAsset asset = getRequiredAsset(tenantId, assetId);
            StorageConfigService.ProductImageCosConfig config = storageConfigService.getRequiredProductImageConfig(tenantId);
            try {
                cosStorageService.deleteObject(config, asset.getObjectKey());
                asset.setStatus(ProductImageAssetStatus.DELETED);
                asset.setBoundProductId(null);
                asset.setDeleteFailedReason(null);
                asset.setDeleteFailedTime(null);
            } catch (IllegalStateException e) {
                asset.setStatus(ProductImageAssetStatus.DELETE_FAILED);
                asset.setDeleteFailedReason(e.getMessage());
                asset.setDeleteFailedTime(LocalDateTime.now());
                log.warn("delete product image failed tenantId={} assetId={} objectKey={}", tenantId, assetId, asset.getObjectKey(), e);
            }
            return productImageAssetRepository.update(asset);
        });
    }

    public ProductImageAsset getRequiredAsset(String tenantId, String assetId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> productImageAssetRepository.findByIdAndTenantId(assetId, tenantId)
            .orElseThrow(() -> new IllegalArgumentException("图片资产不存在")));
    }

    private void validateUploadRequest(
        StorageConfigService.ProductImageCosConfig config,
        CreateProductImagePresignRequest request
    ) {
        String contentType = request.contentType().trim();
        if (!config.allowedMimeTypes().contains(contentType)) {
            throw new IllegalArgumentException("图片类型不支持");
        }
        if (request.fileSize() > config.maxFileSize()) {
            throw new IllegalArgumentException("图片大小超过限制");
        }
    }

    private static String buildObjectKey(String basePath, String tenantId, String draftId, String filename) {
        String safeBasePath = trimSlashes(basePath);
        String safeFilename = filename.trim().replaceAll("[^A-Za-z0-9._-]", "-");
        return safeBasePath + "/" + tenantId + "/ai-products/draft/" + draftId + "/" + draftId + "-" + safeFilename;
    }

    private static String buildTenantPrefix(String basePath, String tenantId) {
        return trimSlashes(basePath) + "/" + tenantId + "/";
    }

    private static String buildAccessUrl(String domain, String objectKey) {
        return domain.endsWith("/") ? domain + objectKey : domain + "/" + objectKey;
    }

    private static String normalizeEtag(String requestEtag, String metadataEtag) {
        String source = requestEtag != null && !requestEtag.isBlank() ? requestEtag : metadataEtag;
        return source == null ? null : source.replace("\"", "").trim();
    }

    private static String trimSlashes(String value) {
        String result = value;
        while (result.startsWith("/")) {
            result = result.substring(1);
        }
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static String resolveOperatorName(String operatorName) {
        return operatorName == null || operatorName.isBlank() ? "system" : operatorName.trim();
    }

    static ProductImageAssetResponse toResponse(ProductImageAsset asset) {
        return new ProductImageAssetResponse(
            asset.getId(),
            asset.getAccessUrl(),
            asset.getObjectKey(),
            asset.getStatus().name(),
            asset.getOriginalFilename()
        );
    }
}
