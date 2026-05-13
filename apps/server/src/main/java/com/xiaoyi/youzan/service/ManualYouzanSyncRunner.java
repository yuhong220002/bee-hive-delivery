package com.xiaoyi.youzan.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.integration.staging.dto.RawSyncResponse;
import com.xiaoyi.integration.staging.dto.YouzanExternalUseridSyncResponse;
import com.xiaoyi.integration.staging.entity.RawYouzanCustomer;
import com.xiaoyi.integration.staging.enums.ExternalUseridStatus;
import com.xiaoyi.integration.staging.repository.RawYouzanCustomerRepository;
import com.xiaoyi.youzan.dto.YouzanProbeResultResponse;
import com.xiaoyi.youzan.repository.YouzanCredentialRepository;
import io.micronaut.context.annotation.Requires;
import io.micronaut.runtime.event.annotation.EventListener;
import io.micronaut.runtime.server.event.ServerStartupEvent;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.stream.Stream;

@Slf4j
@Singleton
@Requires(property = "manual.youzan.sync.once", value = "true")
public class ManualYouzanSyncRunner {
    private final TenantContextAccessor tenantContextAccessor;
    private final YouzanCredentialRepository credentialRepository;
    private final RawYouzanCustomerRepository rawYouzanCustomerRepository;
    private final YouzanRawSyncService youzanRawSyncService;
    private final YouzanProbeService youzanProbeService;

    public ManualYouzanSyncRunner(
        TenantContextAccessor tenantContextAccessor,
        YouzanCredentialRepository credentialRepository,
        RawYouzanCustomerRepository rawYouzanCustomerRepository,
        YouzanRawSyncService youzanRawSyncService,
        YouzanProbeService youzanProbeService
    ) {
        this.tenantContextAccessor = tenantContextAccessor;
        this.credentialRepository = credentialRepository;
        this.rawYouzanCustomerRepository = rawYouzanCustomerRepository;
        this.youzanRawSyncService = youzanRawSyncService;
        this.youzanProbeService = youzanProbeService;
    }

    @EventListener
    public void onStartup(ServerStartupEvent event) {
        String tenantId = System.getProperty("manual.youzan.sync.tenant", "system");
        String mode = System.getProperty("manual.youzan.sync.mode", "all");
        tenantContextAccessor.withTenantId(tenantId, () -> {
            logProbeResult("customer-list", youzanProbeService.probeCustomerList(tenantId, 1, 20, null));
            logProbeResult("order-list", youzanProbeService.probeOrders(tenantId, null, null, 1, 20));
            logProbeResult("tag-list", youzanProbeService.probeTagCategoryList(tenantId, "", 1, 20));

            String configId = credentialRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalStateException("youzan credential not found"))
                .getId();

            RawSyncResponse customerResponse = shouldRun(mode, "customer")
                ? youzanRawSyncService.syncCustomers(configId)
                : new RawSyncResponse(true, 0, 0);
            RawSyncResponse tagResponse = shouldRun(mode, "tag")
                ? safeRawSync(() -> youzanRawSyncService.syncTags(configId))
                : new RawSyncResponse(true, 0, 0);
            RawSyncResponse orderResponse = shouldRun(mode, "order")
                ? youzanRawSyncService.syncOrders(configId)
                : new RawSyncResponse(true, 0, 0);

            List<String> rawRecordIds = Stream.concat(
                    rawYouzanCustomerRepository.findByTenantIdAndSourceConfigIdAndExternalUseridStatus(
                        tenantId,
                        configId,
                        ExternalUseridStatus.PENDING
                    ).stream(),
                    rawYouzanCustomerRepository.findByTenantIdAndSourceConfigIdAndExternalUseridStatus(
                        tenantId,
                        configId,
                        ExternalUseridStatus.FAILED
                    ).stream()
                )
                .map(RawYouzanCustomer::getId)
                .limit(200)
                .toList();

            YouzanExternalUseridSyncResponse externalUseridResponse = !shouldRun(mode, "customer") || rawRecordIds.isEmpty()
                ? new YouzanExternalUseridSyncResponse(true, 0, 0)
                : safeExternalUseridSync(() -> youzanRawSyncService.syncExternalUserid(configId, rawRecordIds), rawRecordIds.size());

            log.info(
                "manual youzan sync finished tenantId={} customerWritten={} customerFailed={} tagWritten={} tagFailed={} orderWritten={} orderFailed={} externalUseridSuccess={} externalUseridFailed={}",
                tenantId,
                customerResponse.writtenCount(),
                customerResponse.failedCount(),
                tagResponse.writtenCount(),
                tagResponse.failedCount(),
                orderResponse.writtenCount(),
                orderResponse.failedCount(),
                externalUseridResponse.successCount(),
                externalUseridResponse.failureCount()
            );
        });
    }

    private RawSyncResponse safeRawSync(java.util.concurrent.Callable<RawSyncResponse> action) {
        try {
            return action.call();
        } catch (Exception e) {
            log.warn("manual youzan sync step failed error={}", e.getMessage());
            return new RawSyncResponse(false, 0, 1);
        }
    }

    private YouzanExternalUseridSyncResponse safeExternalUseridSync(
        java.util.concurrent.Callable<YouzanExternalUseridSyncResponse> action,
        int rawCount
    ) {
        try {
            return action.call();
        } catch (Exception e) {
            log.warn("manual youzan externalUserid sync failed error={}", e.getMessage());
            return new YouzanExternalUseridSyncResponse(false, 0, rawCount);
        }
    }

    private void logProbeResult(String label, YouzanProbeResultResponse result) {
        String responseBody = result.responseBody();
        String truncated = responseBody == null ? null : responseBody.substring(0, Math.min(responseBody.length(), 1200));
        log.info(
            "youzan probe label={} success={} message={} responseBody={}",
            label,
            result.success(),
            result.message(),
            truncated
        );
    }

    private boolean shouldRun(String mode, String target) {
        return "all".equalsIgnoreCase(mode) || target.equalsIgnoreCase(mode);
    }
}
