package com.xiaoyi.scheduler.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.scheduler.enums.ChunkExecutionMode;
import com.xiaoyi.scheduler.enums.ChunkStrategy;
import com.xiaoyi.scheduler.enums.ScheduleStrategy;
import com.xiaoyi.scheduler.enums.TaskMode;
import com.xiaoyi.scheduler.spi.ChunkExecutionResult;
import com.xiaoyi.scheduler.spi.PlannedChunk;
import com.xiaoyi.scheduler.spi.ScheduledTaskHandler;
import com.xiaoyi.scheduler.spi.TaskChunkContext;
import com.xiaoyi.scheduler.spi.TaskPlan;
import com.xiaoyi.scheduler.spi.TaskPlanContext;
import com.xiaoyi.wework.service.WeworkContactDiscoveryService;
import com.xiaoyi.wework.service.WeworkRawSyncService;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class WeworkFullContactRawSyncTaskHandler implements ScheduledTaskHandler {

    public static final String TASK_CODE = "wework_raw_contact_full_sync";

    private static final int DEFAULT_DETAIL_CHUNK_SIZE = 100;
    private static final int DEFAULT_DETAIL_PARALLELISM = 8;
    private static final int DEFAULT_EMPLOYEE_PAGE_SIZE = 1000;

    private final ObjectMapper objectMapper;
    private final WeworkContactDiscoveryService discoveryService;
    private final WeworkRawSyncService weworkRawSyncService;

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }

    @Override
    public String getTaskName() {
        return "企微全量外部联系人RAW同步";
    }

    @Override
    public String getDefaultCron() {
        return "0 0 2 * * ?";
    }

    @Override
    public String getDefaultParams() {
        return """
            {"configId":"","detailChunkSize":100,"detailParallelism":8,"employeePageSize":1000,"skipDisabledOwners":true}
            """;
    }

    @Override
    public TaskMode getTaskMode() {
        return TaskMode.BATCH;
    }

    @Override
    public ChunkStrategy getChunkStrategy() {
        return ChunkStrategy.PAGE;
    }

    @Override
    public ChunkExecutionMode getChunkExecutionMode() {
        return ChunkExecutionMode.SEQUENTIAL;
    }

    @Override
    public int getDefaultMaxChunkConcurrency() {
        return 1;
    }

    @Override
    public String getDescription() {
        return "发现企微外部联系人并按分片拉详情写入RAW";
    }

    @Override
    public String getModuleName() {
        return "wework";
    }

    @Override
    public TaskPlan plan(TaskPlanContext context) throws Exception {
        FullSyncTaskParams params = parseTaskParams(context.paramsJson());
        WeworkContactDiscoveryService.DiscoveryResult discoveryResult = discoveryService.discover(
            params.configId(),
            params.skipDisabledOwners(),
            params.employeePageSize()
        );

        List<String> externalUserIds = discoveryResult.contacts().stream()
            .map(WeworkContactDiscoveryService.DiscoveredExternalContact::externalUserId)
            .filter(value -> value != null && !value.isBlank())
            .collect(java.util.stream.Collectors.collectingAndThen(
                java.util.stream.Collectors.toCollection(LinkedHashSet::new),
                ArrayList::new
            ));

        List<PlannedChunk> plannedChunks = buildDetailChunks(context.runId(), params, externalUserIds);

        String progressMessage = String.format(
            "owners=%d deduplicatedExternalUsers=%d chunks=%d",
            discoveryResult.ownerCount(),
            externalUserIds.size(),
            plannedChunks.size()
        );
        log.info(
            "wework full sync stage=plan runId={} configId={} ownerCount={} externalUserCount={} chunkCount={}",
            context.runId(),
            params.configId(),
            discoveryResult.ownerCount(),
            externalUserIds.size(),
            plannedChunks.size()
        );
        return new TaskPlan(plannedChunks, (long) externalUserIds.size(), "DISCOVERY_PLANNED", progressMessage);
    }

    @Override
    public ChunkExecutionResult executeChunk(TaskChunkContext context) throws Exception {
        DetailChunkParams params = parseChunkParams(context.paramsJson());
        if (params.externalUserIds().isEmpty()) {
            return ChunkExecutionResult.success(0, 0, 0, 0, "DETAIL_DONE", "chunk has no external users");
        }

        WeworkRawSyncService.DetailSyncResult detailSyncResult = weworkRawSyncService.syncContactDetails(
            params.configId(),
            params.externalUserIds(),
            params.detailParallelism()
        );

        String progressMessage = String.format(
            "chunkNo=%d processed=%d success=%d failed=%d",
            context.chunkNo(),
            detailSyncResult.processedCount(),
            detailSyncResult.successCount(),
            detailSyncResult.failedCount()
        );
        String errorMessage = null;
        if (detailSyncResult.failedCount() > 0) {
            errorMessage = String.format(
                "runId=%s chunkNo=%d configId=%s failedCount=%d",
                context.runId(),
                context.chunkNo(),
                params.configId(),
                detailSyncResult.failedCount()
            );
            log.warn("wework full sync stage=detail-partial-failed {}", errorMessage);
        }
        log.info(
            "wework full sync stage=detail runId={} chunkNo={} processed={} success={} failed={}",
            context.runId(),
            context.chunkNo(),
            detailSyncResult.processedCount(),
            detailSyncResult.successCount(),
            detailSyncResult.failedCount()
        );

        return new ChunkExecutionResult(
            detailSyncResult.processedCount(),
            detailSyncResult.successCount(),
            detailSyncResult.failedCount(),
            0,
            "DETAIL_DONE",
            progressMessage,
            errorMessage
        );
    }

    private FullSyncTaskParams parseTaskParams(String paramsJson) {
        try {
            FullSyncTaskParams parsed = objectMapper.readValue(paramsJson, FullSyncTaskParams.class);
            String configId = parsed.configId() == null ? "" : parsed.configId().trim();
            if (configId.isBlank()) {
                throw new IllegalArgumentException("configId不能为空");
            }
            int detailChunkSize = parsed.detailChunkSize() <= 0 ? DEFAULT_DETAIL_CHUNK_SIZE : parsed.detailChunkSize();
            int detailParallelism = parsed.detailParallelism() <= 0 ? DEFAULT_DETAIL_PARALLELISM : parsed.detailParallelism();
            int employeePageSize = parsed.employeePageSize() <= 0 ? DEFAULT_EMPLOYEE_PAGE_SIZE : parsed.employeePageSize();
            return new FullSyncTaskParams(configId, detailChunkSize, detailParallelism, employeePageSize, parsed.skipDisabledOwners());
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("任务参数JSON格式错误: " + ex.getMessage(), ex);
        }
    }

    private DetailChunkParams parseChunkParams(String paramsJson) {
        try {
            DetailChunkParams parsed = objectMapper.readValue(paramsJson, DetailChunkParams.class);
            String configId = parsed.configId() == null ? "" : parsed.configId().trim();
            if (configId.isBlank()) {
                throw new IllegalArgumentException("chunk参数缺少configId");
            }
            int detailParallelism = parsed.detailParallelism() <= 0 ? DEFAULT_DETAIL_PARALLELISM : parsed.detailParallelism();
            List<String> externalUserIds = parsed.externalUserIds() == null ? List.of() : parsed.externalUserIds().stream()
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .toList();
            return new DetailChunkParams(configId, detailParallelism, externalUserIds);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("chunk参数JSON格式错误: " + ex.getMessage(), ex);
        }
    }

    private List<PlannedChunk> buildDetailChunks(String runId, FullSyncTaskParams taskParams, List<String> externalUserIds) throws JsonProcessingException {
        List<PlannedChunk> plannedChunks = new ArrayList<>();
        List<List<String>> partitions = partition(externalUserIds, taskParams.detailChunkSize());
        for (int i = 0; i < partitions.size(); i++) {
            List<String> partition = partitions.get(i);
            DetailChunkParams chunkParams = new DetailChunkParams(taskParams.configId(), taskParams.detailParallelism(), partition);
            plannedChunks.add(new PlannedChunk(
                i + 1,
                runId + "-detail-" + (i + 1),
                objectMapper.writeValueAsString(chunkParams),
                ScheduleStrategy.IMMEDIATE,
                null,
                LocalDateTime.now(),
                (long) partition.size()
            ));
        }

        if (plannedChunks.isEmpty()) {
            DetailChunkParams emptyParams = new DetailChunkParams(taskParams.configId(), taskParams.detailParallelism(), List.of());
            plannedChunks.add(new PlannedChunk(
                1,
                runId + "-detail-1",
                objectMapper.writeValueAsString(emptyParams),
                ScheduleStrategy.IMMEDIATE,
                null,
                LocalDateTime.now(),
                0L
            ));
        }
        return plannedChunks;
    }

    private List<List<String>> partition(List<String> values, int size) {
        List<List<String>> result = new ArrayList<>();
        for (int i = 0; i < values.size(); i += size) {
            result.add(values.subList(i, Math.min(values.size(), i + size)));
        }
        return result;
    }

    private record FullSyncTaskParams(
        String configId,
        int detailChunkSize,
        int detailParallelism,
        int employeePageSize,
        boolean skipDisabledOwners
    ) {
    }

    private record DetailChunkParams(
        String configId,
        int detailParallelism,
        List<String> externalUserIds
    ) {
    }
}
