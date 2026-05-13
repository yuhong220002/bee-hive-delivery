package com.xiaoyi.scheduler.service;

import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.scheduling.annotation.Scheduled;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class SchedulerBootstrapService {

    private final DatabaseTaskScheduler scheduler;

    @Scheduled(fixedDelay = "30s")
    public void planningLoop() {
        scheduler.planScheduledTasks(TenantConstants.SYSTEM_TENANT_ID);
    }

    @Scheduled(fixedDelay = "2s")
    public void dispatchLoop() {
        scheduler.dispatchDueChunks(TenantConstants.SYSTEM_TENANT_ID);
    }
}
