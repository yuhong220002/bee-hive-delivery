package com.xiaoyi.aimodel.service;

import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.runtime.event.annotation.EventListener;
import io.micronaut.runtime.server.event.ServerStartupEvent;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Singleton
@Slf4j
public class ExternalSyncBootstrapService {
    private final ExternalSyncConfigStateService configStateService;

    public ExternalSyncBootstrapService(ExternalSyncConfigStateService configStateService) {
        this.configStateService = configStateService;
    }

    @EventListener
    public void onStartup(ServerStartupEvent ignored) {
        String tenantId = TenantConstants.SYSTEM_TENANT_ID;
        configStateService.ensureSyncConfigs(tenantId);
        log.info("Initialized external sync configs for tenant={}", tenantId);
    }
}
