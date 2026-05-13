package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.ExternalSyncExecuteResponse;
import com.xiaoyi.aimodel.enums.AiExternalSyncConfigItem;
import com.xiaoyi.aimodel.enums.AiExternalSyncStatus;
import com.xiaoyi.aimodel.exception.AiExternalSyncConflictException;
import com.xiaoyi.aimodel.exception.AiExternalSyncException;
import com.xiaoyi.aimodel.service.AiConfigChangedEvent;
import com.xiaoyi.aimodel.service.ExternalSyncConfigStateService;
import com.xiaoyi.aimodel.service.ExternalSyncMutationService;
import com.xiaoyi.aimodel.service.ExternalSyncService;
import com.xiaoyi.aimodel.service.ModelsDevSyncClient;
import com.xiaoyi.platformconfig.repository.PlatformConfigRepository;
import com.xiaoyi.platformconfig.service.PlatformConfigService;
import io.micronaut.context.event.ApplicationEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class ExternalSyncServiceTest {

    @Mock
    private PlatformConfigService platformConfigService;
    @Mock
    private PlatformConfigRepository platformConfigRepository;
    @Mock
    private ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    @Mock
    private ModelsDevSyncClient modelsDevSyncClient;
    @Mock
    private ExternalSyncMutationService mutationService;
    @Mock
    private ExternalSyncConfigStateService configStateService;

    private ExternalSyncService externalSyncService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        externalSyncService = new ExternalSyncService(
            platformConfigService,
            platformConfigRepository,
            eventPublisher,
            modelsDevSyncClient,
            mutationService,
            configStateService
        );
    }

    @Test
    void execute_shouldHandle304NoUpdate() {
        prepareLockSuccess();
        when(platformConfigService.getValueOrDefault("system", AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.LAST_ETAG.getConfigCode(), "")).thenReturn("\"etag-1\"");
        when(modelsDevSyncClient.fetch("\"etag-1\"")).thenReturn(new ModelsDevSyncClient.FetchResult(true, "\"etag-1\"", null));

        ExternalSyncExecuteResponse response = externalSyncService.execute("system", "u1", null);

        assertEquals("NO_UPDATE", response.status());
        assertEquals(0, response.providersAdded());
        assertEquals(0, response.providersUpdated());
        assertEquals(0, response.providersMissingFromUpstream());
        assertEquals(0, response.providersSkippedManual());
        assertEquals(0, response.modelsAdded());
        assertEquals(0, response.modelsUpdated());
        assertEquals(0, response.modelsMissingFromUpstream());
        assertEquals(0, response.modelsSkippedManual());
        assertEquals("No upstream changes detected.", response.message());
        assertTrue(response.durationMs() >= 0);
        assertNotNull(response.executedAt());
        verify(configStateService).updateSyncStatus(eq("system"), any(), eq("\"etag-1\""), eq(AiExternalSyncStatus.NO_UPDATE));
        verify(mutationService, never()).syncPayload(anyString(), anyString(), any());
        verify(eventPublisher, never()).publishEvent(any(AiConfigChangedEvent.class));
    }

    @Test
    void execute_shouldSyncOn200() {
        prepareLockSuccess();
        when(platformConfigService.getValueOrDefault("system", AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.LAST_ETAG.getConfigCode(), "")).thenReturn(null);
        String payload = """
            {
              "zai": {
                "id": "zai",
                "name": "Z.AI",
                "api": "https://api.z.ai/api/paas/v4",
                "doc": "https://docs.z.ai",
                "env": ["OPENAI_API_KEY"],
                "models": {
                  "gpt-4o-mini": {
                    "id": "gpt-4o-mini",
                    "name": "GPT-4o Mini",
                    "reasoning": true,
                    "tool_call": true,
                    "modalities": {"output": ["text"]},
                    "limit": {"context": 204800, "output": 131072},
                    "cost": {"input": 1, "output": 3.2}
                  }
                }
              }
            }
            """;
        when(modelsDevSyncClient.fetch(null)).thenReturn(new ModelsDevSyncClient.FetchResult(false, "\"etag-2\"", payload));
        ExternalSyncMutationService.SyncSummary summary = new ExternalSyncMutationService.SyncSummary(1, 2, 3, 4, 5, 6, 7, 8);
        when(mutationService.syncPayload(eq("u1"), anyString(), eq(payload))).thenReturn(summary);

        ExternalSyncExecuteResponse response = externalSyncService.execute("system", "u1", "req-1");

        assertEquals("SUCCESS", response.status());
        assertEquals(1, response.providersAdded());
        assertEquals(2, response.providersUpdated());
        assertEquals(3, response.providersMissingFromUpstream());
        assertEquals(4, response.providersSkippedManual());
        assertEquals(5, response.modelsAdded());
        assertEquals(6, response.modelsUpdated());
        assertEquals(7, response.modelsMissingFromUpstream());
        assertEquals(8, response.modelsSkippedManual());
        assertEquals("External sync completed successfully.", response.message());
        assertTrue(response.durationMs() >= 0);
        assertNotNull(response.executedAt());
        verify(mutationService).syncPayload(eq("u1"), eq("req-1"), eq(payload));
        verify(eventPublisher).publishEvent(any(AiConfigChangedEvent.class));
        verify(configStateService).updateSyncStatus(eq("system"), any(), eq("\"etag-2\""), eq(AiExternalSyncStatus.SUCCESS));
    }

    @Test
    void execute_shouldGenerateRequestIdWhenHeaderMissing() {
        prepareLockSuccess();
        when(platformConfigService.getValueOrDefault("system", AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.LAST_ETAG.getConfigCode(), "")).thenReturn(null);
        String payload = """
            {
              "zai": {
                "id": "zai",
                "name": "Z.AI",
                "models": {}
              }
            }
            """;
        when(modelsDevSyncClient.fetch(null)).thenReturn(new ModelsDevSyncClient.FetchResult(false, "\"etag-2\"", payload));
        when(mutationService.syncPayload(eq("u1"), anyString(), eq(payload)))
            .thenReturn(new ExternalSyncMutationService.SyncSummary(0, 0, 0, 0, 0, 0, 0, 0));

        externalSyncService.execute("system", "u1", null);

        ArgumentCaptor<String> requestIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(mutationService).syncPayload(eq("u1"), requestIdCaptor.capture(), eq(payload));
        String requestId = requestIdCaptor.getValue();
        assertEquals(false, requestId == null || requestId.isBlank());
        assertEquals(false, requestId.startsWith("RUNNING:"));
    }

    @Test
    void execute_shouldMarkFailedWhenFetchError() {
        prepareLockSuccess();
        when(platformConfigService.getValueOrDefault("system", AiExternalSyncConfigItem.MODULE_CODE,
            AiExternalSyncConfigItem.LAST_ETAG.getConfigCode(), "")).thenReturn("\"etag-1\"");
        when(modelsDevSyncClient.fetch("\"etag-1\"")).thenThrow(new AiExternalSyncException("boom"));

        assertThrows(AiExternalSyncException.class, () -> externalSyncService.execute("system", "u1", null));
        verify(configStateService).updateSyncStatus(eq("system"), any(), eq("\"etag-1\""), eq(AiExternalSyncStatus.FAILED));
    }

    @Test
    void execute_shouldReturnConflictWhenLockBusy() {
        when(platformConfigRepository.compareAndSetConfigValue(
            eq("system"),
            eq(AiExternalSyncConfigItem.MODULE_CODE),
            eq(AiExternalSyncConfigItem.EXECUTION_LOCK.getConfigCode()),
            eq("IDLE"),
            anyString()
        )).thenReturn(0L);

        assertThrows(AiExternalSyncConflictException.class, () -> externalSyncService.execute("system", "u1", null));
        verify(modelsDevSyncClient, never()).fetch(any());
    }

    private void prepareLockSuccess() {
        when(platformConfigRepository.compareAndSetConfigValue(
            eq("system"),
            eq(AiExternalSyncConfigItem.MODULE_CODE),
            eq(AiExternalSyncConfigItem.EXECUTION_LOCK.getConfigCode()),
            eq("IDLE"),
            anyString()
        )).thenReturn(1L);
        when(platformConfigRepository.compareAndSetConfigValue(
            eq("system"),
            eq(AiExternalSyncConfigItem.MODULE_CODE),
            eq(AiExternalSyncConfigItem.EXECUTION_LOCK.getConfigCode()),
            anyString(),
            eq("IDLE")
        )).thenReturn(1L);
    }
}
