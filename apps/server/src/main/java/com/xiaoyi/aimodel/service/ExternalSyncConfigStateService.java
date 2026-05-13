package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.enums.AiExternalSyncConfigItem;
import com.xiaoyi.aimodel.enums.AiExternalSyncStatus;
import com.xiaoyi.platformconfig.entity.PlatformConfig;
import com.xiaoyi.platformconfig.service.PlatformConfigService;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Singleton
public class ExternalSyncConfigStateService {
    private final PlatformConfigService platformConfigService;

    public ExternalSyncConfigStateService(PlatformConfigService platformConfigService) {
        this.platformConfigService = platformConfigService;
    }

    @Transactional
    public void ensureSyncConfigs(String tenantId) {
        List<PlatformConfig> existingConfigs = platformConfigService.getModuleConfigs(tenantId, AiExternalSyncConfigItem.MODULE_CODE);
        Set<String> existingCodes = new HashSet<>();
        for (PlatformConfig config : existingConfigs) {
            existingCodes.add(config.getConfigCode());
        }
        for (AiExternalSyncConfigItem item : AiExternalSyncConfigItem.values()) {
            if (existingCodes.contains(item.getConfigCode())) {
                continue;
            }
            platformConfigService.upsert(
                tenantId,
                AiExternalSyncConfigItem.MODULE_CODE,
                AiExternalSyncConfigItem.MODULE_NAME,
                item.getConfigCode(),
                item.getConfigName(),
                item.getDefaultValue(),
                item.getDescription()
            );
        }
    }

    @Transactional
    public void updateSyncStatus(String tenantId, OffsetDateTime executedAt, String etag, AiExternalSyncStatus status) {
        platformConfigService.setValue(
            tenantId,
            AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.LAST_EXECUTED_AT.getConfigCode(),
            executedAt.toString()
        );
        platformConfigService.setValue(
            tenantId,
            AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.LAST_STATUS.getConfigCode(),
            status.name()
        );
        platformConfigService.setValue(
            tenantId,
            AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.LAST_ETAG.getConfigCode(),
            etag == null ? "" : etag
        );
    }
}
