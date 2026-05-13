package com.xiaoyi.wework.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.wework.dto.WeworkCredentials;
import com.xiaoyi.wework.entity.WeworkConfig;
import com.xiaoyi.wework.exception.WeworkConfigNotFoundException;
import com.xiaoyi.wework.repository.WeworkConfigRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@Singleton
@RequiredArgsConstructor
public class WeworkCredentialService {
    private final WeworkConfigRepository repository;
    private final TenantContextAccessor tenantContextAccessor;

    public Optional<WeworkCredentials> getCredentials(String tenantId) {
        return tenantContextAccessor.withTenantId(tenantId,
            () -> repository.findByTenantIdAndEnabledTrue(tenantId).map(this::toCredentials));
    }

    public WeworkCredentials getRequiredCredentials(String tenantId) {
        return getCredentials(tenantId)
            .orElseThrow(() -> new WeworkConfigNotFoundException("Wework config not found for tenant " + tenantId));
    }

    private WeworkCredentials toCredentials(WeworkConfig config) {
        return new WeworkCredentials(config.getCorpId(), config.getAgentId(), config.getSecret());
    }
}
