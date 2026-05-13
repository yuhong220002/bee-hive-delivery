package com.xiaoyi.asset.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.platformconfig.entity.PlatformConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StorageConfigServiceTest {

    @Mock
    private EntityManager entityManager;

    private StorageConfigService storageConfigService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        storageConfigService = new StorageConfigService(entityManager, new ObjectMapper());
    }

    @Test
    void buildConfig_shouldBuildSuccessfully() {
        StorageConfigService.ProductImageCosConfig config = storageConfigService.buildConfig(
            "tenant-a",
            List.of(
                config("tenant-a", StorageConfigService.CONFIG_CODE_BUCKET, "bucket-a"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_REGION, "ap-guangzhou"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_DOMAIN, "https://example.com"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_BASE_PATH, "tenants"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_SECRET_ID, "secret-id"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_SECRET_KEY, "secret-key"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_MAX_FILE_SIZE, "5242880"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_ALLOWED_MIME_TYPES, "[\"image/jpeg\",\"image/png\"]")
            )
        );

        assertEquals("tenant-a", config.tenantId());
        assertEquals("bucket-a", config.bucket());
        assertEquals("ap-guangzhou", config.region());
        assertEquals("https://example.com", config.domain());
        assertEquals("tenants", config.basePath());
        assertEquals(5242880L, config.maxFileSize());
        assertEquals(List.of("image/jpeg", "image/png"), config.allowedMimeTypes());
    }

    @Test
    void buildConfig_shouldThrowWhenMissingValue() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> storageConfigService.buildConfig(
            "tenant-a",
            List.of(
                config("tenant-a", StorageConfigService.CONFIG_CODE_BUCKET, "bucket-a"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_REGION, "ap-guangzhou")
            )
        ));

        assertEquals("租户tenant-a缺少COS配置: COS_DOMAIN", ex.getMessage());
    }

    @Test
    void buildConfig_shouldThrowWhenMaxFileSizeInvalid() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> storageConfigService.buildConfig(
            "tenant-a",
            List.of(
                config("tenant-a", StorageConfigService.CONFIG_CODE_BUCKET, "bucket-a"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_REGION, "ap-guangzhou"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_DOMAIN, "https://example.com"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_BASE_PATH, "tenants"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_SECRET_ID, "secret-id"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_SECRET_KEY, "secret-key"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_MAX_FILE_SIZE, "abc"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_ALLOWED_MIME_TYPES, "[\"image/jpeg\"]")
            )
        ));

        assertEquals("租户tenant-a的COS配置非法: COS_MAX_FILE_SIZE", ex.getMessage());
    }

    @Test
    void buildConfig_shouldThrowWhenAllowedMimeTypesInvalid() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> storageConfigService.buildConfig(
            "tenant-a",
            List.of(
                config("tenant-a", StorageConfigService.CONFIG_CODE_BUCKET, "bucket-a"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_REGION, "ap-guangzhou"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_DOMAIN, "https://example.com"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_BASE_PATH, "tenants"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_SECRET_ID, "secret-id"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_SECRET_KEY, "secret-key"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_MAX_FILE_SIZE, "123"),
                config("tenant-a", StorageConfigService.CONFIG_CODE_ALLOWED_MIME_TYPES, "oops")
            )
        ));

        assertEquals("租户tenant-a的COS配置非法: COS_ALLOWED_MIME_TYPES", ex.getMessage());
    }

    private PlatformConfig config(String tenantId, String code, String value) {
        PlatformConfig config = new PlatformConfig();
        config.setTenantId(tenantId);
        config.setModuleCode(StorageConfigService.MODULE_CODE);
        config.setConfigCode(code);
        config.setConfigValue(value);
        return config;
    }
}
