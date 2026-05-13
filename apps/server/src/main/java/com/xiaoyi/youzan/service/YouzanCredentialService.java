package com.xiaoyi.youzan.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.youzan.dto.YouzanCredentials;
import com.xiaoyi.youzan.entity.YouzanCredential;
import com.xiaoyi.youzan.exception.YouzanCredentialNotFoundException;
import com.xiaoyi.youzan.repository.YouzanCredentialRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@Singleton
@RequiredArgsConstructor
public class YouzanCredentialService {
    private final YouzanCredentialRepository repository;
    private final TenantContextAccessor tenantContextAccessor;

    public Optional<YouzanCredentials> getCredentials(String tenantId) {
        return tenantContextAccessor.withTenantId(tenantId,
            () -> repository.findByTenantId(tenantId).map(this::toCredentials));
    }

    public YouzanCredentials getRequiredCredentials(String tenantId) {
        return getCredentials(tenantId)
            .orElseThrow(() -> new YouzanCredentialNotFoundException(
                "Youzan credentials not found for tenant " + tenantId));
    }

    private YouzanCredentials toCredentials(YouzanCredential credential) {
        return new YouzanCredentials(
            credential.getClientId(),
            credential.getClientSecret(),
            credential.getGrantId()
        );
    }
}
