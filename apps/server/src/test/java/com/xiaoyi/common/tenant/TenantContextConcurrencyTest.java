package com.xiaoyi.common.tenant;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TenantContextConcurrencyTest {

    private final TenantContextAccessor accessor = new DefaultTenantContextAccessor();

    @Test
    void isolatesTenantContextAcrossConcurrentTasks() throws ExecutionException, InterruptedException {
        var executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<String>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                String tenantId = "tenant-" + i;
                tasks.add(() -> accessor.withTenantId(tenantId, TenantContextUtils::requireTenantId));
            }

            List<Future<String>> results = executor.invokeAll(tasks);
            for (int i = 0; i < results.size(); i++) {
                assertEquals("tenant-" + i, results.get(i).get());
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
