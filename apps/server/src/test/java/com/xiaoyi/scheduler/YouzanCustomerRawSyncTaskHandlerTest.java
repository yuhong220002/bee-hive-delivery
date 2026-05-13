package com.xiaoyi.scheduler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.integration.staging.dto.RawSyncResponse;
import com.xiaoyi.scheduler.handler.YouzanCustomerRawSyncTaskHandler;
import com.xiaoyi.scheduler.spi.ChunkExecutionResult;
import com.xiaoyi.scheduler.spi.TaskChunkContext;
import com.xiaoyi.scheduler.spi.TaskPlan;
import com.xiaoyi.scheduler.spi.TaskPlanContext;
import com.xiaoyi.youzan.service.YouzanManualSyncGateway;
import com.xiaoyi.youzan.service.YouzanRawSyncService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class YouzanCustomerRawSyncTaskHandlerTest {

    @Mock
    YouzanRawSyncService youzanRawSyncService;

    @Test
    void planShouldOnlyCreatePageChunksForMonthsWithData() throws Exception {
        YouzanCustomerRawSyncTaskHandler handler = new YouzanCustomerRawSyncTaskHandler(new ObjectMapper(), youzanRawSyncService);

        when(youzanRawSyncService.probeCustomersByCreated(eq("cfg-1"), any(LocalDateTime.class), any(LocalDateTime.class), eq(1)))
            .thenAnswer(invocation -> {
                LocalDateTime start = invocation.getArgument(1);
                int month = start.getMonthValue();
                if (month == 1) {
                    return new YouzanManualSyncGateway.CustomerPageResult(120, 120, java.util.List.of());
                }
                return new YouzanManualSyncGateway.CustomerPageResult(0, 0, java.util.List.of());
            });

        TaskPlan plan = handler.plan(new TaskPlanContext(
            "system",
            "run-1",
            YouzanCustomerRawSyncTaskHandler.TASK_CODE,
            "{" +
                "\"configId\":\"cfg-1\"," +
                "\"syncMode\":\"BACKFILL_CREATED\"," +
                "\"startMonth\":\"2020-01\"," +
                "\"endMonth\":\"2020-02\"," +
                "\"pageProbeSize\":1," +
                "\"pageSize\":100," +
                "\"pageLimit\":500," +
                "\"enableDayFallbackWhenMonthOverLimit\":true" +
            "}",
            null,
            LocalDateTime.now()
        ));

        assertEquals(2, plan.chunks().size());
        assertEquals(120L, plan.totalRecordCount());

        JsonNode firstChunkParams = new ObjectMapper().readTree(plan.chunks().getFirst().paramsJson());
        assertEquals("MONTH", firstChunkParams.get("periodType").asText());
        assertEquals("2020-01", firstChunkParams.get("periodLabel").asText());
        assertEquals(1, firstChunkParams.get("pageNo").asInt());
    }

    @Test
    void planShouldFallbackToDailyChunksWhenMonthExceedsPageLimit() throws Exception {
        YouzanCustomerRawSyncTaskHandler handler = new YouzanCustomerRawSyncTaskHandler(new ObjectMapper(), youzanRawSyncService);

        when(youzanRawSyncService.probeCustomersByCreated(eq("cfg-1"), any(LocalDateTime.class), any(LocalDateTime.class), eq(1)))
            .thenAnswer(invocation -> {
                LocalDateTime start = invocation.getArgument(1);
                LocalDateTime end = invocation.getArgument(2);
                if (start.toLocalDate().getDayOfMonth() == 1 && end.toLocalDate().getDayOfMonth() > 1) {
                    return new YouzanManualSyncGateway.CustomerPageResult(25001, 25001, java.util.List.of());
                }
                if (start.toLocalDate().getDayOfMonth() == 2) {
                    return new YouzanManualSyncGateway.CustomerPageResult(120, 120, java.util.List.of());
                }
                return new YouzanManualSyncGateway.CustomerPageResult(0, 0, java.util.List.of());
            });

        TaskPlan plan = handler.plan(new TaskPlanContext(
            "system",
            "run-1",
            YouzanCustomerRawSyncTaskHandler.TASK_CODE,
            "{" +
                "\"configId\":\"cfg-1\"," +
                "\"syncMode\":\"BACKFILL_CREATED\"," +
                "\"startMonth\":\"2020-01\"," +
                "\"endMonth\":\"2020-01\"," +
                "\"pageProbeSize\":1," +
                "\"pageSize\":100," +
                "\"pageLimit\":500," +
                "\"enableDayFallbackWhenMonthOverLimit\":true" +
            "}",
            null,
            LocalDateTime.now()
        ));

        assertEquals(2, plan.chunks().size());
        assertEquals(120L, plan.totalRecordCount());

        JsonNode firstChunkParams = new ObjectMapper().readTree(plan.chunks().getFirst().paramsJson());
        assertEquals("DAY", firstChunkParams.get("periodType").asText());
        assertEquals("2020-01-02", firstChunkParams.get("periodLabel").asText());
    }

    @Test
    void planShouldCreateExplicitEmptyChunkWhenNoMonthHasData() throws Exception {
        YouzanCustomerRawSyncTaskHandler handler = new YouzanCustomerRawSyncTaskHandler(new ObjectMapper(), youzanRawSyncService);

        when(youzanRawSyncService.probeCustomersByCreated(eq("cfg-1"), any(LocalDateTime.class), any(LocalDateTime.class), eq(1)))
            .thenReturn(new YouzanManualSyncGateway.CustomerPageResult(0, 0, java.util.List.of()));

        TaskPlan plan = handler.plan(new TaskPlanContext(
            "system",
            "run-1",
            YouzanCustomerRawSyncTaskHandler.TASK_CODE,
            "{" +
                "\"configId\":\"cfg-1\"," +
                "\"syncMode\":\"BACKFILL_CREATED\"," +
                "\"startMonth\":\"2020-01\"," +
                "\"endMonth\":\"2020-01\"," +
                "\"pageProbeSize\":1," +
                "\"pageSize\":100," +
                "\"pageLimit\":500," +
                "\"enableDayFallbackWhenMonthOverLimit\":true" +
            "}",
            null,
            LocalDateTime.now()
        ));

        assertEquals(1, plan.chunks().size());
        JsonNode params = new ObjectMapper().readTree(plan.chunks().getFirst().paramsJson());
        assertEquals("EMPTY", params.get("periodType").asText());
    }

    @Test
    void planShouldFailWhenSingleDayStillExceedsPageLimit() {
        YouzanCustomerRawSyncTaskHandler handler = new YouzanCustomerRawSyncTaskHandler(new ObjectMapper(), youzanRawSyncService);

        when(youzanRawSyncService.probeCustomersByCreated(eq("cfg-1"), any(LocalDateTime.class), any(LocalDateTime.class), eq(1)))
            .thenAnswer(invocation -> {
                LocalDateTime start = invocation.getArgument(1);
                LocalDateTime end = invocation.getArgument(2);
                if (start.toLocalDate().getDayOfMonth() == 1 && end.toLocalDate().getDayOfMonth() > 1) {
                    return new YouzanManualSyncGateway.CustomerPageResult(50001, 50001, java.util.List.of());
                }
                if (start.toLocalDate().getDayOfMonth() == 2) {
                    return new YouzanManualSyncGateway.CustomerPageResult(50001, 50001, java.util.List.of());
                }
                return new YouzanManualSyncGateway.CustomerPageResult(0, 0, java.util.List.of());
            });

        assertThrows(IllegalArgumentException.class, () -> handler.plan(new TaskPlanContext(
            "system",
            "run-1",
            YouzanCustomerRawSyncTaskHandler.TASK_CODE,
            "{" +
                "\"configId\":\"cfg-1\"," +
                "\"syncMode\":\"BACKFILL_CREATED\"," +
                "\"startMonth\":\"2020-01\"," +
                "\"endMonth\":\"2020-01\"," +
                "\"pageProbeSize\":1," +
                "\"pageSize\":100," +
                "\"pageLimit\":500," +
                "\"enableDayFallbackWhenMonthOverLimit\":true" +
            "}",
            null,
            LocalDateTime.now()
        )));
    }

    @Test
    void executeChunkShouldSyncSinglePage() throws Exception {
        YouzanCustomerRawSyncTaskHandler handler = new YouzanCustomerRawSyncTaskHandler(new ObjectMapper(), youzanRawSyncService);

        when(youzanRawSyncService.syncCustomersByCreatedPage(
            eq("cfg-1"),
            eq(LocalDateTime.of(2020, 1, 1, 0, 0, 0)),
            eq(LocalDateTime.of(2020, 1, 31, 23, 59, 59)),
            eq(2),
            eq(100)
        )).thenReturn(new RawSyncResponse(true, 2, 1));

        ChunkExecutionResult result = handler.executeChunk(new TaskChunkContext(
            "system",
            "run-1",
            "chunk-1",
            2,
            "{" +
                "\"configId\":\"cfg-1\"," +
                "\"periodType\":\"MONTH\"," +
                "\"periodLabel\":\"2020-01\"," +
                "\"windowStart\":\"2020-01-01 00:00:00\"," +
                "\"windowEnd\":\"2020-01-31 23:59:59\"," +
                "\"pageNo\":2," +
                "\"pageSize\":100," +
                "\"totalPages\":2," +
                "\"totalResults\":120" +
            "}",
            0
        ));

        assertEquals(3, result.processedCount());
        assertEquals(2, result.successCount());
        assertEquals(1, result.failedCount());
        verify(youzanRawSyncService).syncCustomersByCreatedPage(
            eq("cfg-1"),
            eq(LocalDateTime.of(2020, 1, 1, 0, 0, 0)),
            eq(LocalDateTime.of(2020, 1, 31, 23, 59, 59)),
            eq(2),
            eq(100)
        );
    }

    @Test
    void executeChunkShouldTreatEmptyChunkAsNoOp() throws Exception {
        YouzanCustomerRawSyncTaskHandler handler = new YouzanCustomerRawSyncTaskHandler(new ObjectMapper(), youzanRawSyncService);

        ChunkExecutionResult result = handler.executeChunk(new TaskChunkContext(
            "system",
            "run-1",
            "chunk-1",
            1,
            "{" +
                "\"configId\":\"cfg-1\"," +
                "\"periodType\":\"EMPTY\"," +
                "\"periodLabel\":\"EMPTY\"," +
                "\"windowStart\":\"2020-01-01 00:00:00\"," +
                "\"windowEnd\":\"2020-01-01 00:00:00\"," +
                "\"pageNo\":1," +
                "\"pageSize\":100," +
                "\"totalPages\":0," +
                "\"totalResults\":0" +
            "}",
            0
        ));

        assertEquals(0, result.processedCount());
        assertEquals(0, result.successCount());
        assertEquals(0, result.failedCount());
        assertNull(result.errorMessage());
    }

    @Test
    void executeChunkShouldSucceedWhenPageHasNoFailures() throws Exception {
        YouzanCustomerRawSyncTaskHandler handler = new YouzanCustomerRawSyncTaskHandler(new ObjectMapper(), youzanRawSyncService);

        when(youzanRawSyncService.syncCustomersByCreatedPage(any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(new RawSyncResponse(true, 1, 0));

        ChunkExecutionResult result = handler.executeChunk(new TaskChunkContext(
            "system",
            "run-1",
            "chunk-1",
            1,
            "{" +
                "\"configId\":\"cfg-1\"," +
                "\"periodType\":\"DAY\"," +
                "\"periodLabel\":\"2020-01-02\"," +
                "\"windowStart\":\"2020-01-02 00:00:00\"," +
                "\"windowEnd\":\"2020-01-02 23:59:59\"," +
                "\"pageNo\":1," +
                "\"pageSize\":100," +
                "\"totalPages\":1," +
                "\"totalResults\":1" +
            "}",
            0
        ));

        assertEquals(1, result.successCount());
        assertEquals(0, result.failedCount());
        assertNull(result.errorMessage());
    }
}
