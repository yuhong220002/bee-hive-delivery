package com.xiaoyi.scheduler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.scheduler.handler.WeworkFullContactRawSyncTaskHandler;
import com.xiaoyi.scheduler.spi.ChunkExecutionResult;
import com.xiaoyi.scheduler.spi.TaskChunkContext;
import com.xiaoyi.scheduler.spi.TaskPlan;
import com.xiaoyi.scheduler.spi.TaskPlanContext;
import com.xiaoyi.wework.service.WeworkContactDiscoveryService;
import com.xiaoyi.wework.service.WeworkRawSyncService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeworkFullContactRawSyncTaskHandlerTest {

    @Mock
    WeworkContactDiscoveryService discoveryService;
    @Mock
    WeworkRawSyncService weworkRawSyncService;

    @Test
    void planShouldDeduplicateInMemoryAndCreateChunkParams() throws Exception {
        WeworkFullContactRawSyncTaskHandler handler = new WeworkFullContactRawSyncTaskHandler(
            new ObjectMapper(),
            discoveryService,
            weworkRawSyncService
        );

        when(discoveryService.discover(eq("cfg-1"), eq(true), eq(1000))).thenReturn(
            new WeworkContactDiscoveryService.DiscoveryResult(
                "tenant-1",
                "cfg-1",
                2,
                List.of(
                    new WeworkContactDiscoveryService.DiscoveredExternalContact("owner-1", "ext-1"),
                    new WeworkContactDiscoveryService.DiscoveredExternalContact("owner-1", "ext-2"),
                    new WeworkContactDiscoveryService.DiscoveredExternalContact("owner-2", "ext-2"),
                    new WeworkContactDiscoveryService.DiscoveredExternalContact("owner-2", "ext-3")
                )
            )
        );

        TaskPlan plan = handler.plan(new TaskPlanContext(
            "tenant-1",
            "run-1",
            WeworkFullContactRawSyncTaskHandler.TASK_CODE,
            "{\"configId\":\"cfg-1\",\"detailChunkSize\":2,\"detailParallelism\":4,\"employeePageSize\":1000,\"skipDisabledOwners\":true}",
            null,
            LocalDateTime.now()
        ));

        assertEquals(2, plan.chunks().size());
        assertEquals(3L, plan.totalRecordCount());

        JsonNode firstChunkParams = new ObjectMapper().readTree(plan.chunks().getFirst().paramsJson());
        JsonNode secondChunkParams = new ObjectMapper().readTree(plan.chunks().get(1).paramsJson());
        assertEquals("cfg-1", firstChunkParams.get("configId").asText());
        assertEquals(4, firstChunkParams.get("detailParallelism").asInt());
        assertEquals(2, firstChunkParams.get("externalUserIds").size());
        assertEquals(1, secondChunkParams.get("externalUserIds").size());
        assertEquals("ext-1", firstChunkParams.get("externalUserIds").get(0).asText());
        assertEquals("ext-2", firstChunkParams.get("externalUserIds").get(1).asText());
        assertEquals("ext-3", secondChunkParams.get("externalUserIds").get(0).asText());
    }

    @Test
    void executeChunkShouldOnlyUseChunkParamsForDetailSync() throws Exception {
        WeworkFullContactRawSyncTaskHandler handler = new WeworkFullContactRawSyncTaskHandler(
            new ObjectMapper(),
            discoveryService,
            weworkRawSyncService
        );

        when(weworkRawSyncService.syncContactDetails("cfg-1", List.of("ext-1", "ext-2"), 3)).thenReturn(
            new WeworkRawSyncService.DetailSyncResult(
                2,
                1,
                1,
                List.of(
                    new WeworkRawSyncService.DetailSyncItemResult("ext-1", true, null),
                    new WeworkRawSyncService.DetailSyncItemResult("ext-2", false, "mock-error")
                )
            )
        );

        ChunkExecutionResult result = handler.executeChunk(new TaskChunkContext(
            "tenant-1",
            "run-1",
            "chunk-1",
            1,
            "{\"configId\":\"cfg-1\",\"detailParallelism\":3,\"externalUserIds\":[\"ext-1\",\"ext-2\"]}",
            0
        ));

        assertEquals(2, result.processedCount());
        assertEquals(1, result.successCount());
        assertEquals(1, result.failedCount());
        assertNotNull(result.errorMessage());
        verifyNoInteractions(discoveryService);
    }

    @Test
    void planAndExecuteShouldFinishOneDiscoveryAndDetailFlow() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        WeworkFullContactRawSyncTaskHandler handler = new WeworkFullContactRawSyncTaskHandler(
            objectMapper,
            discoveryService,
            weworkRawSyncService
        );

        when(discoveryService.discover(eq("cfg-1"), eq(true), eq(1000))).thenReturn(
            new WeworkContactDiscoveryService.DiscoveryResult(
                "tenant-1",
                "cfg-1",
                1,
                List.of(
                    new WeworkContactDiscoveryService.DiscoveredExternalContact("owner-1", "ext-1"),
                    new WeworkContactDiscoveryService.DiscoveredExternalContact("owner-1", "ext-2")
                )
            )
        );
        when(weworkRawSyncService.syncContactDetails(eq("cfg-1"), eq(List.of("ext-1", "ext-2")), eq(8))).thenReturn(
            new WeworkRawSyncService.DetailSyncResult(
                2,
                2,
                0,
                List.of(
                    new WeworkRawSyncService.DetailSyncItemResult("ext-1", true, null),
                    new WeworkRawSyncService.DetailSyncItemResult("ext-2", true, null)
                )
            )
        );

        TaskPlan plan = handler.plan(new TaskPlanContext(
            "tenant-1",
            "run-1",
            WeworkFullContactRawSyncTaskHandler.TASK_CODE,
            "{\"configId\":\"cfg-1\",\"detailChunkSize\":100,\"detailParallelism\":8,\"employeePageSize\":1000,\"skipDisabledOwners\":true}",
            null,
            LocalDateTime.now()
        ));
        ChunkExecutionResult result = handler.executeChunk(new TaskChunkContext(
            "tenant-1",
            "run-1",
            "chunk-1",
            1,
            plan.chunks().getFirst().paramsJson(),
            0
        ));

        assertEquals(1, plan.chunks().size());
        assertEquals(2, result.successCount());
        assertEquals(0, result.failedCount());
        assertNull(result.errorMessage());
    }
}
