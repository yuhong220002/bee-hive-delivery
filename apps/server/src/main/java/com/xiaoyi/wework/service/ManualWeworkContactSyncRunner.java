package com.xiaoyi.wework.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.annotation.Requires;
import io.micronaut.runtime.event.annotation.EventListener;
import io.micronaut.runtime.server.event.ServerStartupEvent;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
@Requires(property = "manual.wework.contact.sync.once", value = "true")
public class ManualWeworkContactSyncRunner {
    private final TenantContextAccessor tenantContextAccessor;
    private final WeworkRawSyncService weworkRawSyncService;

    public ManualWeworkContactSyncRunner(TenantContextAccessor tenantContextAccessor, WeworkRawSyncService weworkRawSyncService) {
        this.tenantContextAccessor = tenantContextAccessor;
        this.weworkRawSyncService = weworkRawSyncService;
    }

    @EventListener
    public void onStartup(ServerStartupEvent event) {
        String tenantId = System.getProperty("manual.wework.contact.tenant", "system");
        String configId = System.getProperty("manual.wework.contact.config-id", "");
        String externalUserId = System.getProperty("manual.wework.contact.external-userid", "");
        String userId = System.getProperty("manual.wework.contact.user-id", "");
        int employeeStart = Integer.parseInt(System.getProperty("manual.wework.contact.employee-start", "0"));
        String employeeLimitRaw = System.getProperty("manual.wework.contact.employee-limit", "");
        Integer employeeLimit = employeeLimitRaw == null || employeeLimitRaw.isBlank() ? null : Integer.parseInt(employeeLimitRaw);
        var response = tenantContextAccessor.withTenantId(tenantId, () -> {
            if (userId != null && !userId.isBlank()) {
                return weworkRawSyncService.syncContactsByUserId(configId, userId);
            }
            if (externalUserId == null || externalUserId.isBlank()) {
                return weworkRawSyncService.syncContacts(configId, employeeStart, employeeLimit);
            }
            return weworkRawSyncService.syncContact(configId, externalUserId);
        });
        log.info(
            "manual wework contact sync finished tenantId={} configId={} userId={} externalUserId={} employeeStart={} employeeLimit={} writtenCount={} failedCount={}",
            tenantId,
            configId,
            userId,
            externalUserId,
            employeeStart,
            employeeLimit,
            response.writtenCount(),
            response.failedCount()
        );
    }
}
