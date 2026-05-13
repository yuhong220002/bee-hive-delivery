package com.xiaoyi.common.model;

import com.xiaoyi.common.tenant.TenantContextElement;
import io.micronaut.core.propagation.PropagatedContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BaseModelTest {

    @Test
    void setsTenantIdOnCreate() {
        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement("tenant-c"));
        try (PropagatedContext.Scope ignored = context.propagate()) {
            TestModel model = new TestModel();
            model.triggerCreate();
            assertEquals("tenant-c", model.getTenantId());
            assertNotNull(model.getId());
            assertNotNull(model.getCreatedTime());
            assertNotNull(model.getUpdatedTime());
        }
    }

    static class TestModel extends BaseModel {
        void triggerCreate() {
            onCreate();
        }
    }
}
