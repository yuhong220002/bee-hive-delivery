package com.xiaoyi.common.tenant;

import java.util.Optional;
import java.util.function.Supplier;

public interface TenantContextAccessor {
    Optional<String> findTenantId();

    String getTenantIdOrSystem();

    String getRequiredTenantId();

    void withTenantId(String tenantId, Runnable action);

    <T> T withTenantId(String tenantId, Supplier<T> action);
}
