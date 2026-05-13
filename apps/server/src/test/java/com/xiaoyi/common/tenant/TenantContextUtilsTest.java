package com.xiaoyi.common.tenant;

import io.micronaut.core.propagation.PropagatedContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenantContextUtilsTest {

    @Test
    void resolvesSystemWhenMissing() {
        assertEquals(TenantConstants.SYSTEM_TENANT_ID, TenantContextUtils.resolveTenantIdOrSystem());
    }

    @Test
    void resolvesFromPropagatedContext() {
        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement("tenant-a"));
        try (PropagatedContext.Scope ignored = context.propagate()) {
            assertTrue(TenantContextUtils.findTenantId().isPresent());
            assertEquals("tenant-a", TenantContextUtils.resolveTenantIdOrSystem());
        }
    }
}
