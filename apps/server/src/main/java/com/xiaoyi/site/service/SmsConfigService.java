package com.xiaoyi.site.service;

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
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class SmsConfigService implements ApplicationEventListener<ServerStartupEvent> {
    public static final String MODULE_CODE = "SMS";
    public static final String CONFIG_CODE_SECRET_ID = "SMS_SECRET_ID";
    public static final String CONFIG_CODE_SECRET_KEY = "SMS_SECRET_KEY";
    public static final String CONFIG_CODE_SDK_APP_ID = "SMS_SDK_APP_ID";
    public static final String CONFIG_CODE_SIGN_NAME = "SMS_SIGN_NAME";
    public static final String CONFIG_CODE_TEMPLATE_ID = "SMS_TEMPLATE_ID";
    public static final String CONFIG_CODE_REGION = "SMS_REGION";
    private static final String DEFAULT_REGION = "ap-guangzhou";

    private final EntityManager entityManager;
    private final Map<String, SmsConfig> cache = new ConcurrentHashMap<>();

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

        Map<String, SmsConfig> loaded = new LinkedHashMap<>();
        for (Map.Entry<String, List<PlatformConfig>> entry : grouped.entrySet()) {
            String tenantId = entry.getKey();
            try {
                loaded.put(tenantId, buildConfig(tenantId, entry.getValue()));
            } catch (IllegalStateException e) {
                log.warn("Skip loading SMS config for tenant={} reason={}", tenantId, e.getMessage());
            }
        }

        cache.clear();
        cache.putAll(loaded);
        log.info("Loaded SMS config for tenants={}", cache.keySet().size());
    }

    @Transactional
    public SmsConfig getConfig(String tenantId) {
        SmsConfig config = cache.get(tenantId);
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

        SmsConfig loaded = buildConfig(tenantId, configs);
        cache.put(tenantId, loaded);
        return loaded;
    }

    SmsConfig buildConfig(String tenantId, List<PlatformConfig> configs) {
        Map<String, String> values = new LinkedHashMap<>();
        for (PlatformConfig config : configs) {
            if (config.getConfigCode() != null) {
                values.put(config.getConfigCode(), config.getConfigValue());
            }
        }

        return new SmsConfig(
            requireValue(tenantId, values, CONFIG_CODE_SECRET_ID),
            requireValue(tenantId, values, CONFIG_CODE_SECRET_KEY),
            requireValue(tenantId, values, CONFIG_CODE_SDK_APP_ID),
            requireValue(tenantId, values, CONFIG_CODE_SIGN_NAME),
            requireValue(tenantId, values, CONFIG_CODE_TEMPLATE_ID),
            resolveRegion(values.get(CONFIG_CODE_REGION))
        );
    }

    private String requireValue(String tenantId, Map<String, String> values, String configCode) {
        String value = values.get(configCode);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("租户" + tenantId + "缺少SMS配置: " + configCode);
        }
        return value.trim();
    }

    private String resolveRegion(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return DEFAULT_REGION;
        }
        return rawValue.trim();
    }

    public record SmsConfig(
        String secretId,
        String secretKey,
        String sdkAppId,
        String signName,
        String templateId,
        String region
    ) {
    }
}
