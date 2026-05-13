package com.xiaoyi.common.repository;

public interface TenantRepositorySupport {
    default String requireTenantId(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId缺失");
        }
        return tenantId;
    }
}
