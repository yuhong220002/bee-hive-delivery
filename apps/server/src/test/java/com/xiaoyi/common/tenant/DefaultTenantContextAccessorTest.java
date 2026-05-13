package com.xiaoyi.common.tenant;

import io.micronaut.core.propagation.PropagatedContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultTenantContextAccessorTest {

    private final DefaultTenantContextAccessor accessor = new DefaultTenantContextAccessor();

    @Test
    void returnsSystemWhenMissing() {
        assertFalse(accessor.findTenantId().isPresent());
        assertEquals(TenantConstants.SYSTEM_TENANT_ID, accessor.getTenantIdOrSystem());
    }

    @Test
    void resolvesTenantFromContext() {
        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement("tenant-b"));
        try (PropagatedContext.Scope ignored = context.propagate()) {
            assertTrue(accessor.findTenantId().isPresent());
            assertEquals("tenant-b", accessor.getRequiredTenantId());
        }
    }
}
