package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import com.xiaoyi.aimodel.repository.AiProviderAuthRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.runtime.event.annotation.EventListener;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Singleton
@Slf4j
public class AiConfigRefreshListener {
    private final AiConfigLoaderService loaderService;
    private final AiProviderAuthRepository providerAuthRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public AiConfigRefreshListener(
        AiConfigLoaderService loaderService,
        AiProviderAuthRepository providerAuthRepository,
        TenantContextAccessor tenantContextAccessor
    ) {
        this.loaderService = loaderService;
        this.providerAuthRepository = providerAuthRepository;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    @EventListener
    public void onConfigChanged(AiConfigChangedEvent event) {
        try {
            if (event.changeType() == AiConfigChangedEvent.ChangeType.PROVIDER_AUTH) {
                var auth = tenantContextAccessor.withTenantId(event.tenantId(), () -> providerAuthRepository
                    .findByTenantIdAndProviderCodeAndAuthType(event.tenantId(), event.providerCode(), AiProviderAuthType.API_KEY)
                    .filter(value -> value.getStatus() == AiConfigStatus.ENABLED)
                    .orElse(null));
                loaderService.refreshProviderAuthSlice(event.tenantId(), event.providerCode(), auth);
            } else {
                loaderService.loadAll();
            }
        } catch (Exception ex) {
            log.warn("AI config refresh failed, keeping previous snapshot: type={}, tenant={}, provider={}, model={}",
                event.changeType(), event.tenantId(), event.providerCode(), event.modelCode(), ex);
        }
    }
}
