package com.xiaoyi.wework.service;

import com.xiaoyi.wework.config.WeworkProperties;
import com.xiaoyi.wework.dto.WeworkCredentials;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.chanjar.weixin.cp.api.WxCpService;
import me.chanjar.weixin.cp.api.impl.WxCpServiceImpl;
import me.chanjar.weixin.cp.config.impl.WxCpDefaultConfigImpl;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@RequiredArgsConstructor
public class TenantAwareWxCpServiceFactory {
    private final WeworkCredentialService credentialService;
    private final WeworkProperties properties;
    private final Map<String, WxCpService> serviceCache = new ConcurrentHashMap<>();

    public WxCpService getWxCpService(String tenantId) {
        return serviceCache.computeIfAbsent(tenantId, this::createService);
    }

    public void clearCache(String tenantId) {
        serviceCache.remove(tenantId);
    }

    private WxCpService createService(String tenantId) {
        WeworkCredentials credentials = credentialService.getRequiredCredentials(tenantId);
        WxCpDefaultConfigImpl config = new WxCpDefaultConfigImpl();
        config.setCorpId(credentials.corpId());
        config.setAgentId(Integer.parseInt(credentials.agentId()));
        config.setCorpSecret(credentials.secret());
        if (properties.getBaseUrl() != null && !properties.getBaseUrl().isBlank()) {
            config.setBaseApiUrl(properties.getBaseUrl());
        }

        WxCpService service = new WxCpServiceImpl();
        service.setWxCpConfigStorage(config);
        return service;
    }
}
