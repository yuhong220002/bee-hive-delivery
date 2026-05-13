package com.xiaoyi.common.repository;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TenantRepositorySupportTest {

    private final TenantRepositorySupport support = new TenantRepositorySupport() {
    };

    @Test
    void requiresTenantId() {
        assertThrows(IllegalArgumentException.class, () -> support.requireTenantId(null));
        assertThrows(IllegalArgumentException.class, () -> support.requireTenantId(" "));
        assertEquals("tenant-x", support.requireTenantId("tenant-x"));
    }
}
