package com.xiaoyi.aimodel.service;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.aimodel.dto.ExternalSyncExecuteResponse;
import com.xiaoyi.aimodel.dto.ExternalSyncStatusResponse;
import com.xiaoyi.aimodel.enums.AiExternalSyncConfigItem;
import com.xiaoyi.aimodel.enums.AiExternalSyncStatus;
import com.xiaoyi.aimodel.exception.AiExternalSyncConflictException;
import com.xiaoyi.aimodel.exception.AiExternalSyncException;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.platformconfig.repository.PlatformConfigRepository;
import com.xiaoyi.platformconfig.service.PlatformConfigService;
import io.micronaut.context.event.ApplicationEventPublisher;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Singleton
@Slf4j
public class ExternalSyncService {
    private static final String LOCK_IDLE = "IDLE";
    private static final String LOCK_RUNNING_PREFIX = "RUNNING:";
    private static final String EVENT_SOURCE_EXTERNAL_SYNC = "external-sync";
    private static final String EXECUTE_MESSAGE_SUCCESS = "External sync completed successfully.";
    private static final String EXECUTE_MESSAGE_NO_UPDATE = "No upstream changes detected.";

    private final PlatformConfigService platformConfigService;
    private final PlatformConfigRepository platformConfigRepository;
    private final ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    private final ModelsDevSyncClient modelsDevSyncClient;
    private final ExternalSyncMutationService mutationService;
    private final ExternalSyncConfigStateService configStateService;

    public ExternalSyncService(
        PlatformConfigService platformConfigService,
        PlatformConfigRepository platformConfigRepository,
        ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher,
        ModelsDevSyncClient modelsDevSyncClient,
        ExternalSyncMutationService mutationService,
        ExternalSyncConfigStateService configStateService
    ) {
        this.platformConfigService = platformConfigService;
        this.platformConfigRepository = platformConfigRepository;
        this.eventPublisher = eventPublisher;
        this.modelsDevSyncClient = modelsDevSyncClient;
        this.mutationService = mutationService;
        this.configStateService = configStateService;
    }

    public ExternalSyncExecuteResponse execute(String tenantId, String actorId, String requestId) {
        requireSystemTenantWrite(tenantId);

        String syncId = LOCK_RUNNING_PREFIX + UlidCreator.getUlid();
        String auditRequestId = resolveRequestId(requestId);
        acquireExecutionLock(tenantId, syncId);
        long startNanos = System.nanoTime();
        OffsetDateTime executedAt = OffsetDateTime.now(ZoneOffset.UTC);

        try {
            String storedEtag = getConfigValue(tenantId, AiExternalSyncConfigItem.LAST_ETAG);
            ExternalApiResponse externalResponse = fetchModelsDev(storedEtag);
            log.info("External sync started: syncId={} tenantId={} etag={}", syncId, tenantId, storedEtag);

            if (externalResponse.notModified()) {
                configStateService.updateSyncStatus(tenantId, executedAt, storedEtag, AiExternalSyncStatus.NO_UPDATE);
                long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
                log.info("External sync finished: syncId={} status={} durationMs={} providersAdded=0 providersUpdated=0 providersMissingFromUpstream=0 providersSkippedManual=0 modelsAdded=0 modelsUpdated=0 modelsMissingFromUpstream=0 modelsSkippedManual=0",
                    syncId, AiExternalSyncStatus.NO_UPDATE.name(), durationMs);
                return new ExternalSyncExecuteResponse(
                    AiExternalSyncStatus.NO_UPDATE.name(),
                    0,
                    0,
                    0,
                    0,
                    0,
                    0,
                    0,
                    0,
                    durationMs,
                    EXECUTE_MESSAGE_NO_UPDATE,
                    executedAt
                );
            }

            ExternalSyncMutationService.SyncSummary summary = mutationService.syncPayload(actorId, auditRequestId, externalResponse.body());
            String latestEtag = normalizeEtag(externalResponse.etag());
            configStateService.updateSyncStatus(tenantId, executedAt, latestEtag == null ? storedEtag : latestEtag, AiExternalSyncStatus.SUCCESS);
            eventPublisher.publishEvent(
                new AiConfigChangedEvent(TenantConstants.SYSTEM_TENANT_ID, EVENT_SOURCE_EXTERNAL_SYNC, null, AiConfigChangedEvent.ChangeType.PROVIDER)
            );

            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
                log.info("External sync finished: syncId={} status={} durationMs={} providersAdded={} providersUpdated={} providersMissingFromUpstream={} providersSkippedManual={} modelsAdded={} modelsUpdated={} modelsMissingFromUpstream={} modelsSkippedManual={}",
                 syncId,
                 AiExternalSyncStatus.SUCCESS.name(),
                 durationMs,
                 summary.providersAdded(),
                 summary.providersUpdated(),
                 summary.providersMissingFromUpstream(),
                 summary.providersSkippedManual(),
                 summary.modelsAdded(),
                 summary.modelsUpdated(),
                 summary.modelsMissingFromUpstream(),
                 summary.modelsSkippedManual());

            return new ExternalSyncExecuteResponse(
                AiExternalSyncStatus.SUCCESS.name(),
                summary.providersAdded(),
                summary.providersUpdated(),
                summary.providersMissingFromUpstream(),
                summary.providersSkippedManual(),
                summary.modelsAdded(),
                summary.modelsUpdated(),
                summary.modelsMissingFromUpstream(),
                summary.modelsSkippedManual(),
                durationMs,
                EXECUTE_MESSAGE_SUCCESS,
                executedAt
            );
        } catch (AiExternalSyncConflictException ex) {
            throw ex;
        } catch (Exception ex) {
            updateSyncStatusSilently(tenantId, executedAt, getConfigValue(tenantId, AiExternalSyncConfigItem.LAST_ETAG), AiExternalSyncStatus.FAILED);
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.warn("External sync failed: syncId={} tenantId={} status={} durationMs={} error={}",
                syncId, tenantId, AiExternalSyncStatus.FAILED.name(), durationMs, ex.getMessage(), ex);
            throw new AiExternalSyncException("外部模型元数据同步失败", ex);
        } finally {
            releaseExecutionLock(tenantId, syncId);
        }
    }

    public ExternalSyncStatusResponse getStatus(String tenantId) {
        requireSystemTenantWrite(tenantId);
        String lastExecutedAtRaw = getConfigValue(tenantId, AiExternalSyncConfigItem.LAST_EXECUTED_AT);
        OffsetDateTime lastExecutedAt = null;
        if (lastExecutedAtRaw != null && !lastExecutedAtRaw.isBlank()) {
            lastExecutedAt = OffsetDateTime.parse(lastExecutedAtRaw);
        }
        return new ExternalSyncStatusResponse(
            lastExecutedAt,
            getConfigValue(tenantId, AiExternalSyncConfigItem.LAST_ETAG),
            getConfigValue(tenantId, AiExternalSyncConfigItem.LAST_STATUS)
        );
    }

    private ExternalApiResponse fetchModelsDev(String etag) {
        String normalized = normalizeEtag(etag);
        ModelsDevSyncClient.FetchResult result = modelsDevSyncClient.fetch(normalized);
        return new ExternalApiResponse(result.notModified(), result.etag(), result.body());
    }

    private void acquireExecutionLock(String tenantId, String syncId) {
        long updated = platformConfigRepository.compareAndSetConfigValue(
            tenantId,
            AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.EXECUTION_LOCK.getConfigCode(),
            LOCK_IDLE,
            syncId
        );
        if (updated == 0) {
            throw new AiExternalSyncConflictException("同步正在进行中");
        }
    }

    private void releaseExecutionLock(String tenantId, String syncId) {
        long updated = platformConfigRepository.compareAndSetConfigValue(
            tenantId,
            AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.EXECUTION_LOCK.getConfigCode(),
            syncId,
            LOCK_IDLE
        );
        if (updated == 0) {
            log.warn("External sync lock release skipped due to lock mismatch: tenantId={} syncId={}", tenantId, syncId);
        }
    }

    private void updateSyncStatusSilently(String tenantId, OffsetDateTime executedAt, String etag, AiExternalSyncStatus status) {
        try {
            configStateService.updateSyncStatus(tenantId, executedAt, etag, status);
        } catch (RuntimeException ex) {
            log.warn("External sync status update failed: tenantId={} status={} etag={} error={}", tenantId, status.name(), etag, ex.getMessage(), ex);
        }
    }

    private String getConfigValue(String tenantId, AiExternalSyncConfigItem item) {
        String value = platformConfigService.getValueOrDefault(
            tenantId,
            AiExternalSyncConfigItem.MODULE_CODE,
            item.getConfigCode(),
            item.getDefaultValue()
        );
        return value == null || value.isBlank() ? null : value;
    }

    private String normalizeEtag(String etag) {
        if (etag == null) {
            return null;
        }
        String trimmed = etag.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed;
        }
        return '"' + trimmed + '"';
    }

    private void requireSystemTenantWrite(String tenantId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            throw new AiPermissionDeniedException("Only system tenant can execute external metadata sync");
        }
    }

    private String resolveRequestId(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            return UlidCreator.getUlid().toString();
        }
        return requestId.trim();
    }

    private record ExternalApiResponse(boolean notModified, String etag, String body) {
    }
}
