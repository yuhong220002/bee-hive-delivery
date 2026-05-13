package com.xiaoyi.integration.fusion.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.integration.fusion.entity.FusionErrorLog;
import com.xiaoyi.integration.fusion.repository.FusionErrorLogRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import jakarta.inject.Singleton;

import java.time.LocalDateTime;

@Singleton
public class FusionErrorLogService {
    private final FusionErrorLogRepository fusionErrorLogRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public FusionErrorLogService(FusionErrorLogRepository fusionErrorLogRepository, TenantContextAccessor tenantContextAccessor) {
        this.fusionErrorLogRepository = fusionErrorLogRepository;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    public FusionErrorLog record(String sourceType, String resourceType, String rawRecordId, String sourceRecordId, String errorType, String errorMessage) {
        FusionErrorLog log = new FusionErrorLog();
        log.setSourceType(sourceType);
        log.setResourceType(resourceType);
        log.setRawRecordId(rawRecordId);
        log.setSourceRecordId(sourceRecordId);
        log.setErrorType(errorType);
        log.setErrorMessage(errorMessage);
        log.setResolved(false);
        return fusionErrorLogRepository.save(log);
    }

    public Page<FusionErrorLog> search(Integer page, Integer size, String sourceType, String resourceType, Boolean resolved) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        Pageable pageable = Pageable.from(page == null || page < 0 ? 0 : page, size == null || size <= 0 ? 20 : Math.min(size, 200));
        return fusionErrorLogRepository.search(tenantId, sourceType, resourceType, resolved, pageable);
    }

    public FusionErrorLog resolve(String id, String actorId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        FusionErrorLog log = fusionErrorLogRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new IllegalArgumentException("错误记录不存在"));
        log.setResolved(true);
        log.setResolvedAt(LocalDateTime.now());
        if (actorId != null && !actorId.isBlank()) {
            log.setResolvedBy(actorId.substring(0, Math.min(actorId.length(), 26)));
        }
        return fusionErrorLogRepository.update(log);
    }
}
