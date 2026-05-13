package com.xiaoyi.scheduler.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.scheduler.entity.ScheduledTaskChunk;
import com.xiaoyi.scheduler.repository.ScheduledTaskChunkRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Singleton
@RequiredArgsConstructor
public class TaskChunkService {

    private final ScheduledTaskChunkRepository chunkRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public List<ScheduledTaskChunk> listByRunId(String tenantId, String runId) {
        return tenantContextAccessor.withTenantId(tenantId, () ->
            chunkRepository.findByTenantIdAndRunIdOrderByChunkNoAsc(tenantId, runId)
        );
    }
}
