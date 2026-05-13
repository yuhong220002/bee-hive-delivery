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
import com.xiaoyi.youzan.service.YouzanManualSyncGateway;
import com.xiaoyi.youzan.service.YouzanRawSyncService;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class YouzanCustomerRawSyncTaskHandler implements ScheduledTaskHandler {

    public static final String TASK_CODE = "youzan_raw_customer_sync";

    private static final String DEFAULT_START_MONTH = "2020-01";
    private static final int DEFAULT_PAGE_PROBE_SIZE = 1;
    private static final int DEFAULT_PAGE_SIZE = 100;
    private static final int DEFAULT_PAGE_LIMIT = 500;
    private static final int CUSTOMER_LIST_API_PAGE_SIZE = 50;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ObjectMapper objectMapper;
    private final YouzanRawSyncService youzanRawSyncService;

    @Override
    public String getTaskCode() {
        return TASK_CODE;
    }

    @Override
    public String getTaskName() {
        return "有赞用户RAW全量同步";
    }

    @Override
    public String getDefaultCron() {
        return "0 0 0 1 1 ? 2099";
    }

    @Override
    public String getDefaultParams() {
        return String.format(
            """
                {"configId":"","syncMode":"BACKFILL_CREATED","startMonth":"%s","endMonth":"%s","pageProbeSize":1,"pageSize":50,"pageLimit":500,"enableDayFallbackWhenMonthOverLimit":true}
                """,
            DEFAULT_START_MONTH,
            YearMonth.now()
        );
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
        return "从2020年起按月探测有赞用户并按页写入RAW";
    }

    @Override
    public String getModuleName() {
        return "youzan";
    }

    @Override
    public TaskPlan plan(TaskPlanContext context) throws Exception {
        FullSyncTaskParams params = parseTaskParams(context.paramsJson());
        List<PlannedChunk> chunks = new ArrayList<>();
        PlanningStats stats = new PlanningStats();

        int chunkNo = 1;
        YearMonth startMonth = parseYearMonth(params.startMonth(), DEFAULT_START_MONTH);
        YearMonth endMonth = parseYearMonth(params.endMonth(), YearMonth.now().toString());
        YearMonth cursor = startMonth;
        while (!cursor.isAfter(endMonth)) {
            stats.plannedMonthCount++;
            LocalDateTime monthStart = cursor.atDay(1).atStartOfDay();
            LocalDateTime monthEnd = cursor.atEndOfMonth().atTime(23, 59, 59);
            YouzanManualSyncGateway.CustomerPageResult probe = youzanRawSyncService.probeCustomersByCreated(
                params.configId(),
                monthStart,
                monthEnd,
                params.pageProbeSize()
            );
            if (probe.totalResults() > 0) {
                stats.activeMonthCount++;
                int sourceTotalPages = computeTotalPages(probe.totalResults(), CUSTOMER_LIST_API_PAGE_SIZE);
                int totalPages = computeTotalPages(probe.totalResults(), params.pageSize());
                if (sourceTotalPages > params.pageLimit()) {
                    if (!params.enableDayFallbackWhenMonthOverLimit()) {
                        throw new IllegalArgumentException("month exceeds pageLimit: " + cursor + " totalPages=" + sourceTotalPages);
                    }
                    stats.monthOverLimitFallbackCount++;
                    chunkNo = buildDailyFallbackChunks(context.runId(), params, cursor, chunks, chunkNo, stats);
                } else {
                    chunkNo = appendPageChunks(
                        context.runId(),
                        params.configId(),
                        "MONTH",
                        cursor.toString(),
                        monthStart,
                        monthEnd,
                        probe.totalResults(),
                        totalPages,
                        params.pageSize(),
                        chunks,
                        chunkNo
                    );
                    stats.totalRecordCount += probe.totalResults();
                }
            }
            cursor = cursor.plusMonths(1);
        }

        if (chunks.isEmpty()) {
            PageChunkParams emptyChunkParams = new PageChunkParams(
                params.configId(),
                "EMPTY",
                "EMPTY",
                formatDateTime(LocalDateTime.now()),
                formatDateTime(LocalDateTime.now()),
                1,
                params.pageSize(),
                0,
                0
            );
            chunks.add(new PlannedChunk(
                1,
                context.runId() + "-empty-1",
                objectMapper.writeValueAsString(emptyChunkParams),
                ScheduleStrategy.IMMEDIATE,
                null,
                LocalDateTime.now(),
                0L
            ));
        }

        String progressMessage = String.format(
            "plannedMonths=%d activeMonths=%d fallbackMonths=%d chunks=%d",
            stats.plannedMonthCount,
            stats.activeMonthCount,
            stats.monthOverLimitFallbackCount,
            chunks.size()
        );
        log.info(
            "youzan raw customer sync stage=plan runId={} configId={} plannedMonths={} activeMonths={} fallbackMonths={} chunkCount={}",
            context.runId(),
            params.configId(),
            stats.plannedMonthCount,
            stats.activeMonthCount,
            stats.monthOverLimitFallbackCount,
            chunks.size()
        );
        return new TaskPlan(chunks, stats.totalRecordCount == 0 ? 0L : stats.totalRecordCount, "CUSTOMER_PAGE_PLANNED", progressMessage);
    }

    @Override
    public ChunkExecutionResult executeChunk(TaskChunkContext context) throws Exception {
        PageChunkParams params = parseChunkParams(context.paramsJson());
        if ("EMPTY".equals(params.periodType())) {
            return ChunkExecutionResult.success(0, 0, 0, 0, "CUSTOMER_PAGE_DONE", "no customers to sync");
        }
        LocalDateTime windowStart = parseDateTime(params.windowStart());
        LocalDateTime windowEnd = parseDateTime(params.windowEnd());
        var response = youzanRawSyncService.syncCustomersByCreatedPage(
            params.configId(),
            windowStart,
            windowEnd,
            params.pageNo(),
            params.pageSize()
        );

        long processedCount = (long) response.writtenCount() + response.failedCount();
        String progressMessage = String.format(
            "periodType=%s period=%s pageNo=%d processed=%d success=%d failed=%d",
            params.periodType(),
            params.periodLabel(),
            params.pageNo(),
            processedCount,
            response.writtenCount(),
            response.failedCount()
        );
        String errorMessage = response.failedCount() > 0
            ? String.format(
                "runId=%s chunkNo=%d configId=%s period=%s pageNo=%d failedCount=%d",
                context.runId(),
                context.chunkNo(),
                params.configId(),
                params.periodLabel(),
                params.pageNo(),
                response.failedCount()
            )
            : null;
        if (errorMessage != null) {
            log.warn("youzan raw customer sync stage=page-partial-failed {}", errorMessage);
        }
        log.info(
            "youzan raw customer sync stage=page runId={} chunkNo={} period={} pageNo={} processed={} success={} failed={}",
            context.runId(),
            context.chunkNo(),
            params.periodLabel(),
            params.pageNo(),
            processedCount,
            response.writtenCount(),
            response.failedCount()
        );

        return new ChunkExecutionResult(
            processedCount,
            response.writtenCount(),
            response.failedCount(),
            0,
            "CUSTOMER_PAGE_DONE",
            progressMessage,
            errorMessage
        );
    }

    private int buildDailyFallbackChunks(
        String runId,
        FullSyncTaskParams params,
        YearMonth month,
        List<PlannedChunk> chunks,
        int nextChunkNo,
        PlanningStats stats
    ) throws JsonProcessingException {
        LocalDate cursor = month.atDay(1);
        LocalDate lastDay = month.atEndOfMonth();
        while (!cursor.isAfter(lastDay)) {
            LocalDateTime dayStart = cursor.atStartOfDay();
            LocalDateTime dayEnd = cursor.atTime(23, 59, 59);
            YouzanManualSyncGateway.CustomerPageResult probe = youzanRawSyncService.probeCustomersByCreated(
                params.configId(),
                dayStart,
                dayEnd,
                params.pageProbeSize()
            );
            if (probe.totalResults() > 0) {
                int sourceTotalPages = computeTotalPages(probe.totalResults(), CUSTOMER_LIST_API_PAGE_SIZE);
                int totalPages = computeTotalPages(probe.totalResults(), params.pageSize());
                if (sourceTotalPages > params.pageLimit()) {
                    throw new IllegalArgumentException("day exceeds pageLimit: " + cursor + " totalPages=" + sourceTotalPages);
                }
                nextChunkNo = appendPageChunks(
                    runId,
                    params.configId(),
                    "DAY",
                    cursor.toString(),
                    dayStart,
                    dayEnd,
                    probe.totalResults(),
                    totalPages,
                    params.pageSize(),
                    chunks,
                    nextChunkNo
                );
                stats.totalRecordCount += probe.totalResults();
            }
            cursor = cursor.plusDays(1);
        }
        return nextChunkNo;
    }

    private int appendPageChunks(
        String runId,
        String configId,
        String periodType,
        String periodLabel,
        LocalDateTime windowStart,
        LocalDateTime windowEnd,
        int totalResults,
        int totalPages,
        int pageSize,
        List<PlannedChunk> chunks,
        int nextChunkNo
    ) throws JsonProcessingException {
        for (int pageNo = 1; pageNo <= totalPages; pageNo++) {
            long recordCount = Math.max(Math.min((long) pageSize, (long) totalResults - (long) (pageNo - 1) * pageSize), 0);
            PageChunkParams chunkParams = new PageChunkParams(
                configId,
                periodType,
                periodLabel,
                formatDateTime(windowStart),
                formatDateTime(windowEnd),
                pageNo,
                pageSize,
                totalPages,
                totalResults
            );
            chunks.add(new PlannedChunk(
                nextChunkNo,
                runId + "-" + periodType.toLowerCase() + "-" + periodLabel + "-p" + pageNo,
                objectMapper.writeValueAsString(chunkParams),
                ScheduleStrategy.IMMEDIATE,
                null,
                LocalDateTime.now(),
                recordCount
            ));
            nextChunkNo++;
        }
        return nextChunkNo;
    }

    private FullSyncTaskParams parseTaskParams(String paramsJson) {
        try {
            FullSyncTaskParams parsed = objectMapper.readValue(paramsJson, FullSyncTaskParams.class);
            String configId = normalizeRequiredText(parsed.configId(), "configId不能为空");
            String syncMode = normalizeRequiredText(parsed.syncMode(), "syncMode不能为空");
            if (!"BACKFILL_CREATED".equals(syncMode)) {
                throw new IllegalArgumentException("仅支持BACKFILL_CREATED");
            }
            YearMonth startMonth = parseYearMonth(parsed.startMonth(), DEFAULT_START_MONTH);
            YearMonth endMonth = parseYearMonth(parsed.endMonth(), YearMonth.now().toString());
            if (endMonth.isBefore(startMonth)) {
                throw new IllegalArgumentException("endMonth不能早于startMonth");
            }
            int pageProbeSize = normalizePositive(parsed.pageProbeSize(), DEFAULT_PAGE_PROBE_SIZE);
            int pageSize = normalizePositive(parsed.pageSize(), DEFAULT_PAGE_SIZE);
            int pageLimit = normalizePositive(parsed.pageLimit(), DEFAULT_PAGE_LIMIT);
            return new FullSyncTaskParams(
                configId,
                syncMode,
                startMonth.toString(),
                endMonth.toString(),
                pageProbeSize,
                pageSize,
                pageLimit,
                parsed.enableDayFallbackWhenMonthOverLimit()
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("任务参数JSON格式错误: " + ex.getMessage(), ex);
        }
    }

    private PageChunkParams parseChunkParams(String paramsJson) {
        try {
            PageChunkParams parsed = objectMapper.readValue(paramsJson, PageChunkParams.class);
            return new PageChunkParams(
                normalizeRequiredText(parsed.configId(), "chunk参数缺少configId"),
                normalizeRequiredText(parsed.periodType(), "chunk参数缺少periodType"),
                normalizeRequiredText(parsed.periodLabel(), "chunk参数缺少periodLabel"),
                normalizeRequiredText(parsed.windowStart(), "chunk参数缺少windowStart"),
                normalizeRequiredText(parsed.windowEnd(), "chunk参数缺少windowEnd"),
                normalizePositive(parsed.pageNo(), 1),
                normalizePositive(parsed.pageSize(), DEFAULT_PAGE_SIZE),
                normalizePositive(parsed.totalPages(), 1),
                Math.max(parsed.totalResults(), 0)
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("chunk参数JSON格式错误: " + ex.getMessage(), ex);
        }
    }

    private String normalizeRequiredText(String value, String message) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return normalized;
    }

    private int normalizePositive(int value, int fallback) {
        return value <= 0 ? fallback : value;
    }

    private int computeTotalPages(int totalResults, int pageSize) {
        if (totalResults <= 0) {
            return 0;
        }
        return (int) Math.ceil(totalResults / (double) pageSize);
    }

    private YearMonth parseYearMonth(String value, String fallback) {
        try {
            return YearMonth.parse(value == null || value.isBlank() ? fallback : value.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("月份格式错误，应为yyyy-MM");
        }
    }

    private LocalDateTime parseDateTime(String value) {
        try {
            return LocalDateTime.parse(value, DATE_TIME_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("时间格式错误，应为yyyy-MM-dd HH:mm:ss");
        }
    }

    private String formatDateTime(LocalDateTime value) {
        return value.format(DATE_TIME_FORMATTER);
    }

    private record FullSyncTaskParams(
        String configId,
        String syncMode,
        String startMonth,
        String endMonth,
        int pageProbeSize,
        int pageSize,
        int pageLimit,
        boolean enableDayFallbackWhenMonthOverLimit
    ) {
    }

    private record PageChunkParams(
        String configId,
        String periodType,
        String periodLabel,
        String windowStart,
        String windowEnd,
        int pageNo,
        int pageSize,
        int totalPages,
        int totalResults
    ) {
    }

    private static final class PlanningStats {
        private int plannedMonthCount;
        private int activeMonthCount;
        private int monthOverLimitFallbackCount;
        private long totalRecordCount;
    }
}
