package com.xiaoyi.common.tenant;

import io.micronaut.core.propagation.PropagatedContext;
import jakarta.inject.Singleton;

import java.util.Optional;
import java.util.function.Supplier;

@Singleton
public final class DefaultTenantContextAccessor implements TenantContextAccessor {

    @Override
    public Optional<String> findTenantId() {
        return PropagatedContext.find()
            .flatMap(context -> context.find(TenantContextElement.class))
            .map(TenantContextElement::getTenantId)
            .filter(value -> value != null && !value.isBlank());
    }

    @Override
    public String getTenantIdOrSystem() {
        return findTenantId().orElse(TenantConstants.SYSTEM_TENANT_ID);
    }

    @Override
    public String getRequiredTenantId() {
        return findTenantId()
            .orElseThrow(() -> new IllegalStateException("tenantId缺失"));
    }

    @Override
    public void withTenantId(String tenantId, Runnable action) {
        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement(tenantId));
        try (PropagatedContext.Scope ignored = context.propagate()) {
            action.run();
        }
    }

    @Override
    public <T> T withTenantId(String tenantId, Supplier<T> action) {
        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement(tenantId));
        return context.propagate(action);
    }
}
