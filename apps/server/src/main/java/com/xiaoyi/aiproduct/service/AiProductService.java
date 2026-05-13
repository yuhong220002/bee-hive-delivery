package com.xiaoyi.aiproduct.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.asset.entity.ProductImageAsset;
import com.xiaoyi.asset.enums.ProductImageAssetStatus;
import com.xiaoyi.asset.service.ProductImageUploadService;
import com.xiaoyi.aiproduct.dto.CreateAiProductRequest;
import com.xiaoyi.aiproduct.entity.AiProduct;
import com.xiaoyi.aiproduct.enums.AiProductSource;
import com.xiaoyi.aiproduct.enums.AiProductStatus;
import com.xiaoyi.aiproduct.exception.AiProductConflictException;
import com.xiaoyi.aiproduct.exception.AiProductNotFoundException;
import com.xiaoyi.aiproduct.repository.AiProductRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.common.util.ValidationUtils;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Singleton
public class AiProductService {
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};
    private static final String SYSTEM_CREATOR_NAME = "system";
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final AiProductRepository aiProductRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final ProductImageUploadService productImageUploadService;

    public AiProductService(
        AiProductRepository aiProductRepository,
        TenantContextAccessor tenantContextAccessor,
        AuditService auditService,
        ObjectMapper objectMapper,
        ProductImageUploadService productImageUploadService
    ) {
        this.aiProductRepository = aiProductRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.productImageUploadService = productImageUploadService;
    }

    public List<AiProduct> list(String keyword, AiProductStatus status) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        String normalizedKeyword = ValidationUtils.normalizeNullable(keyword, 200);
        return normalizedKeyword == null && status == null
            ? aiProductRepository.findByTenantIdOrderByUpdatedTimeDesc(tenantId)
            : aiProductRepository.search(tenantId, normalizedKeyword, status);
    }

    public AiProduct detail(String productId) {
        return getById(productId, tenantContextAccessor.getRequiredTenantId());
    }

    @Transactional
    public AiProduct create(String tenantId, CreateAiProductRequest request) {
        return create(tenantId, request, null);
    }

    @Transactional
    public AiProduct create(String tenantId, CreateAiProductRequest request, String operatorName) {
        return createInternal(tenantId, request, operatorName, AiProductSource.MANUAL, AuditAction.CREATE);
    }

    @Transactional
    public AiProduct createImported(String tenantId, CreateAiProductRequest request) {
        return createImported(tenantId, request, null);
    }

    @Transactional
    public AiProduct createImported(String tenantId, CreateAiProductRequest request, String operatorName) {
        return createInternal(tenantId, request, operatorName, AiProductSource.IMPORT, AuditAction.CREATE);
    }

    @Transactional
    public AiProduct update(String tenantId, String productId, com.xiaoyi.aiproduct.dto.UpdateAiProductRequest request) {
        return update(tenantId, productId, request, null);
    }

    @Transactional
    public AiProduct update(String tenantId, String productId, com.xiaoyi.aiproduct.dto.UpdateAiProductRequest request, String operatorName) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            AiProduct product = getById(productId, tenantId);
            String name = ValidationUtils.normalizeRequired(request.name(), "商品名称不能为空", 200);
            String productLink = normalizeUrl(request.productLink(), "商品链接不能为空");
            if (aiProductRepository.existsDuplicateExcludingId(tenantId, name, productLink, productId)) {
                throw new AiProductConflictException("商品名称和链接组合已存在");
            }
            product.setName(name);
            product.setDescription(ValidationUtils.normalizeRequired(request.description(), "商品介绍不能为空", 2000));
            product.setPricingAmount(normalizeAmount(request.pricingAmount(), "定价不能为空"));
            product.setPriceRedlineAmount(normalizeAmount(request.priceRedlineAmount(), "价格红线不能为空"));
            validatePriceRedline(product.getPricingAmount(), product.getPriceRedlineAmount());
            product.setProductLink(productLink);
            product.setTriggerKeywords(serializeKeywords(normalizeKeywords(request.triggerKeywords())));
            String imageObjectKey = ValidationUtils.normalizeNullable(request.imageObjectKey(), 500);
            String requestedPhotoAssetId = normalizePhotoAssetId(request.photoAssetId());
            String previousPhotoAssetId = product.getPhotoAssetId();
            String newAssetId;
            if (imageObjectKey != null) {
                // 新上传图片：验证 COS 对象并创建 BOUND asset
                String imageOriginalFilename = ValidationUtils.normalizeNullable(request.imageOriginalFilename(), 255);
                ProductImageAsset asset = productImageUploadService.verifyAndCreateBoundAsset(
                    tenantId, imageObjectKey, imageOriginalFilename, productId, operatorName
                );
                newAssetId = asset.getId();
                product.setPhotoAssetId(asset.getId());
                product.setPhotoUrl(asset.getAccessUrl());
            } else if (requestedPhotoAssetId != null) {
                ProductImageAsset asset = validateRequestedPhotoAsset(tenantId, productId, previousPhotoAssetId, requestedPhotoAssetId);
                newAssetId = asset.getId();
                product.setPhotoAssetId(asset.getId());
                product.setPhotoUrl(asset.getAccessUrl());
            } else {
                // 移除图片
                newAssetId = null;
                product.setPhotoAssetId(null);
                product.setPhotoUrl(null);
            }
            AiProduct updated = aiProductRepository.update(product);
            deleteReplacedAssetIfNecessary(tenantId, previousPhotoAssetId, newAssetId);
            auditService.record(resolveAuditActorId(operatorName), "USER", AuditAction.UPDATE, "AI_PRODUCT", updated.getId(), "SUCCESS", null, null);
            return updated;
        });
    }

    @Transactional
    public void delete(String tenantId, String productId) {
        delete(tenantId, productId, null);
    }

    @Transactional
    public void delete(String tenantId, String productId, String operatorName) {
        tenantContextAccessor.withTenantId(tenantId, () -> {
            AiProduct product = getById(productId, tenantId);
            aiProductRepository.delete(product);
            deleteAssetIfPresent(tenantId, product.getPhotoAssetId());
            auditService.record(resolveAuditActorId(operatorName), "USER", AuditAction.DELETE, "AI_PRODUCT", productId, "SUCCESS", null, null);
        });
    }

    public AiProduct getById(String productId, String tenantId) {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("productId不能为空");
        }
        return aiProductRepository.findByIdAndTenantId(productId, tenantId)
            .orElseThrow(() -> new AiProductNotFoundException("商品不存在"));
    }

    public List<String> deserializeKeywords(String rawKeywords) {
        if (rawKeywords == null || rawKeywords.isBlank()) {
            return List.of();
        }
        try {
            List<String> values = objectMapper.readValue(rawKeywords, STRING_LIST);
            return values == null ? List.of() : values;
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("商品关键词数据损坏", e);
        }
    }

    public boolean existsDuplicate(String tenantId, String name, String productLink) {
        return aiProductRepository.existsByTenantIdAndNameAndProductLink(tenantId, name, productLink);
    }

    private AiProduct createInternal(
        String tenantId,
        CreateAiProductRequest request,
        String operatorName,
        AiProductSource source,
        AuditAction action
    ) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            String name = ValidationUtils.normalizeRequired(request.name(), "商品名称不能为空", 200);
            String productLink = normalizeUrl(request.productLink(), "商品链接不能为空");
            if (aiProductRepository.existsByTenantIdAndNameAndProductLink(tenantId, name, productLink)) {
                throw new AiProductConflictException("商品名称和链接组合已存在");
            }
            AiProduct product = new AiProduct();
            product.setName(name);
            product.setDescription(ValidationUtils.normalizeRequired(request.description(), "商品介绍不能为空", 2000));
            product.setPhotoUrl(resolveCreatePhotoUrl(source, request.photoUrl(), request.imageObjectKey()));
            product.setPricingAmount(normalizeAmount(request.pricingAmount(), "定价不能为空"));
            product.setPriceRedlineAmount(normalizeAmount(request.priceRedlineAmount(), "价格红线不能为空"));
            validatePriceRedline(product.getPricingAmount(), product.getPriceRedlineAmount());
            product.setProductLink(productLink);
            product.setCreatorName(resolveCreatorName(operatorName, tenantId));
            product.setTriggerKeywords(serializeKeywords(normalizeKeywords(request.triggerKeywords())));
            product.setStatus(AiProductStatus.ACTIVE);
            product.setSource(source);
            AiProduct created = aiProductRepository.save(product);
            String imageObjectKey = ValidationUtils.normalizeNullable(request.imageObjectKey(), 500);
            if (imageObjectKey != null) {
                String imageOriginalFilename = ValidationUtils.normalizeNullable(request.imageOriginalFilename(), 255);
                ProductImageAsset asset = productImageUploadService.verifyAndCreateBoundAsset(
                    tenantId, imageObjectKey, imageOriginalFilename, created.getId(), operatorName
                );
                created.setPhotoAssetId(asset.getId());
                created.setPhotoUrl(asset.getAccessUrl());
                created = aiProductRepository.update(created);
            }
            auditService.record(resolveAuditActorId(operatorName), "USER", action, "AI_PRODUCT", created.getId(), "SUCCESS", null, null);
            return created;
        });
    }

    private static BigDecimal normalizeAmount(BigDecimal value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("金额必须大于0");
        }
        return value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private static void validatePriceRedline(BigDecimal pricingAmount, BigDecimal priceRedlineAmount) {
        if (priceRedlineAmount.compareTo(pricingAmount) > 0) {
            throw new IllegalArgumentException("价格红线不能高于定价");
        }
    }

    private List<String> normalizeKeywords(List<String> triggerKeywords) {
        if (triggerKeywords == null || triggerKeywords.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String keyword : triggerKeywords) {
            String normalizedKeyword = ValidationUtils.normalizeNullable(keyword, 50);
            if (normalizedKeyword != null) {
                normalized.add(normalizedKeyword);
            }
        }
        if (normalized.size() > 20) {
            throw new IllegalArgumentException("触发关键词数量不能超过20个");
        }
        return new ArrayList<>(normalized);
    }

    private String serializeKeywords(List<String> triggerKeywords) {
        if (triggerKeywords == null || triggerKeywords.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(triggerKeywords);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("触发关键词序列化失败", e);
        }
    }

    private static String normalizeOptionalUrl(String value) {
        String url = ValidationUtils.normalizeNullable(value, 1000);
        if (url == null) {
            return null;
        }
        return normalizeUrl(url, "图片链接不能为空");
    }

    private static String normalizeUrl(String value, String emptyMessage) {
        String url = ValidationUtils.normalizeRequired(value, emptyMessage, 1000);
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                throw new IllegalArgumentException("链接必须为http或https");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new IllegalArgumentException("链接格式不合法");
            }
            return uri.toString();
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("链接格式不合法");
        }
    }

    private static String resolveCreatePhotoUrl(AiProductSource source, String photoUrl, String imageObjectKey) {
        if (source == AiProductSource.IMPORT) {
            return normalizeOptionalUrl(photoUrl);
        }
        // 手动创建走 imageObjectKey 链路，photoUrl 不再使用
        return null;
    }

    private static String normalizePhotoAssetId(String photoAssetId) {
        return ValidationUtils.normalizeNullable(photoAssetId, 26);
    }

    private void deleteReplacedAssetIfNecessary(String tenantId, String previousPhotoAssetId, String requestedPhotoAssetId) {
        if (previousPhotoAssetId == null || previousPhotoAssetId.equals(requestedPhotoAssetId)) {
            return;
        }
        deleteAssetIfPresent(tenantId, previousPhotoAssetId);
    }

    private void deleteAssetIfPresent(String tenantId, String photoAssetId) {
        if (photoAssetId == null || photoAssetId.isBlank()) {
            return;
        }
        try {
            productImageUploadService.markAssetDeleted(tenantId, photoAssetId);
        } catch (IllegalArgumentException ignored) {
            // 历史商品可能只保留了无效的 photoAssetId，不阻塞当前商品操作。
        }
    }

    private ProductImageAsset validateRequestedPhotoAsset(
        String tenantId,
        String productId,
        String previousPhotoAssetId,
        String requestedPhotoAssetId
    ) {
        if (previousPhotoAssetId == null || !previousPhotoAssetId.equals(requestedPhotoAssetId)) {
            throw new IllegalArgumentException("photoAssetId与当前商品绑定图片不一致");
        }
        ProductImageAsset asset = productImageUploadService.getRequiredAsset(tenantId, requestedPhotoAssetId);
        if (asset.getStatus() != ProductImageAssetStatus.BOUND) {
            throw new IllegalArgumentException("图片资产状态不允许绑定商品");
        }
        if (!productId.equals(asset.getBoundProductId())) {
            throw new IllegalArgumentException("图片资产未绑定当前商品");
        }
        return asset;
    }

    private static String resolveCreatorName(String operatorName, String tenantId) {
        String normalizedOperator = ValidationUtils.normalizeNullable(operatorName, 100);
        return normalizedOperator != null ? normalizedOperator : SYSTEM_CREATOR_NAME;
    }

    private static String resolveAuditActorId(String operatorName) {
        String normalizedOperator = ValidationUtils.normalizeNullable(operatorName, 100);
        return normalizedOperator != null ? normalizedOperator : SYSTEM_CREATOR_NAME;
    }
}
