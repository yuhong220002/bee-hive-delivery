package com.xiaoyi.common.tenant;

import io.micronaut.core.propagation.PropagatedContext;

import java.util.Optional;

public final class TenantContextUtils {
    private TenantContextUtils() {
    }

    public static Optional<String> findTenantId() {
        return PropagatedContext.find()
            .flatMap(context -> context.find(TenantContextElement.class))
            .map(TenantContextElement::getTenantId)
            .filter(value -> value != null && !value.isBlank());
    }

    public static String requireTenantId() {
        return findTenantId()
            .orElseThrow(() -> new IllegalStateException("tenantId缺失"));
    }

    public static String resolveTenantIdOrSystem() {
        return findTenantId().orElse(TenantConstants.SYSTEM_TENANT_ID);
    }
}
