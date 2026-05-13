package com.xiaoyi.common.tenant;

import io.micronaut.core.propagation.PropagatedContextElement;

public final class TenantContextElement implements PropagatedContextElement {
    private final String tenantId;

    public TenantContextElement(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getTenantId() {
        return tenantId;
    }
}
