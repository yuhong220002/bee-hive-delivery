package com.xiaoyi.asset.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.platformconfig.entity.PlatformConfig;
import io.micronaut.context.event.ApplicationEventListener;
import io.micronaut.runtime.server.event.ServerStartupEvent;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class StorageConfigService implements ApplicationEventListener<ServerStartupEvent> {
    public static final String MODULE_CODE = "AI_PRODUCT_IMAGE";
    public static final String CONFIG_CODE_BUCKET = "COS_BUCKET";
    public static final String CONFIG_CODE_REGION = "COS_REGION";
    public static final String CONFIG_CODE_DOMAIN = "COS_DOMAIN";
    public static final String CONFIG_CODE_BASE_PATH = "COS_BASE_PATH";
    public static final String CONFIG_CODE_SECRET_ID = "COS_SECRET_ID";
    public static final String CONFIG_CODE_SECRET_KEY = "COS_SECRET_KEY";
    public static final String CONFIG_CODE_MAX_FILE_SIZE = "COS_MAX_FILE_SIZE";
    public static final String CONFIG_CODE_ALLOWED_MIME_TYPES = "COS_ALLOWED_MIME_TYPES";

    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};

    private final EntityManager entityManager;
    private final ObjectMapper objectMapper;
    private final Map<String, ProductImageCosConfig> cache = new ConcurrentHashMap<>();

    @Override
    public void onApplicationEvent(ServerStartupEvent event) {
        reloadAll();
    }

    @Transactional
    public void reloadAll() {
        List<PlatformConfig> configs = entityManager.createQuery(
                "select p from PlatformConfig p where p.moduleCode = :moduleCode",
                PlatformConfig.class
            )
            .setParameter("moduleCode", MODULE_CODE)
            .getResultList();

        Map<String, List<PlatformConfig>> grouped = new LinkedHashMap<>();
        for (PlatformConfig config : configs) {
            grouped.computeIfAbsent(config.getTenantId(), ignored -> new ArrayList<>()).add(config);
        }

        Map<String, ProductImageCosConfig> loaded = new LinkedHashMap<>();
        for (Map.Entry<String, List<PlatformConfig>> entry : grouped.entrySet()) {
            loaded.put(entry.getKey(), buildConfig(entry.getKey(), entry.getValue()));
        }

        cache.clear();
        cache.putAll(loaded);
        log.info("Loaded AI product image COS config for tenants={}", cache.keySet().size());
    }

    @Transactional
    public ProductImageCosConfig getRequiredProductImageConfig(String tenantId) {
        ProductImageCosConfig config = cache.get(tenantId);
        if (config != null) {
            return config;
        }

        List<PlatformConfig> configs = entityManager.createQuery(
                "select p from PlatformConfig p where p.moduleCode = :moduleCode and p.tenantId = :tenantId",
                PlatformConfig.class
            )
            .setParameter("moduleCode", MODULE_CODE)
            .setParameter("tenantId", tenantId)
            .getResultList();

        ProductImageCosConfig loaded = buildConfig(tenantId, configs);
        cache.put(tenantId, loaded);
        return loaded;
    }

    ProductImageCosConfig buildConfig(String tenantId, List<PlatformConfig> configs) {
        Map<String, String> values = new LinkedHashMap<>();
        for (PlatformConfig config : configs) {
            if (config.getConfigCode() != null) {
                values.put(config.getConfigCode(), config.getConfigValue());
            }
        }

        return new ProductImageCosConfig(
            tenantId,
            requireValue(tenantId, values, CONFIG_CODE_BUCKET),
            requireValue(tenantId, values, CONFIG_CODE_REGION),
            requireValue(tenantId, values, CONFIG_CODE_DOMAIN),
            requireValue(tenantId, values, CONFIG_CODE_BASE_PATH),
            requireValue(tenantId, values, CONFIG_CODE_SECRET_ID),
            requireValue(tenantId, values, CONFIG_CODE_SECRET_KEY),
            parseMaxFileSize(tenantId, requireValue(tenantId, values, CONFIG_CODE_MAX_FILE_SIZE)),
            parseAllowedMimeTypes(tenantId, requireValue(tenantId, values, CONFIG_CODE_ALLOWED_MIME_TYPES))
        );
    }

    private String requireValue(String tenantId, Map<String, String> values, String configCode) {
        String value = values.get(configCode);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("租户" + tenantId + "缺少COS配置: " + configCode);
        }
        return value.trim();
    }

    private long parseMaxFileSize(String tenantId, String rawValue) {
        try {
            long value = Long.parseLong(rawValue);
            if (value <= 0) {
                throw new IllegalStateException("租户" + tenantId + "的COS配置非法: " + CONFIG_CODE_MAX_FILE_SIZE);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalStateException("租户" + tenantId + "的COS配置非法: " + CONFIG_CODE_MAX_FILE_SIZE, e);
        }
    }

    private List<String> parseAllowedMimeTypes(String tenantId, String rawValue) {
        try {
            List<String> values = objectMapper.readValue(rawValue, STRING_LIST_TYPE);
            if (values == null || values.isEmpty()) {
                throw new IllegalStateException("租户" + tenantId + "缺少COS配置: " + CONFIG_CODE_ALLOWED_MIME_TYPES);
            }
            List<String> normalized = values.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
            if (normalized.isEmpty()) {
                throw new IllegalStateException("租户" + tenantId + "缺少COS配置: " + CONFIG_CODE_ALLOWED_MIME_TYPES);
            }
            return normalized;
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("租户" + tenantId + "的COS配置非法: " + CONFIG_CODE_ALLOWED_MIME_TYPES, e);
        }
    }

    public record ProductImageCosConfig(
        String tenantId,
        String bucket,
        String region,
        String domain,
        String basePath,
        String secretId,
        String secretKey,
        long maxFileSize,
        List<String> allowedMimeTypes
    ) {
    }
}
