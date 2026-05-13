package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiBackedInboxSidebarRefreshExecutorTest {
    private InboxSidebarInsightGenerationService insightGenerationService;
    private SidebarSuggestionGenerationService suggestionGenerationService;
    private TenantContextAccessor tenantContextAccessor;
    private ExecutorService blockingExecutor;
    private AiBackedInboxSidebarRefreshExecutor executor;

    @BeforeEach
    void setUp() {
        insightGenerationService = Mockito.mock(InboxSidebarInsightGenerationService.class);
        suggestionGenerationService = Mockito.mock(SidebarSuggestionGenerationService.class);
        tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        Mockito.when(tenantContextAccessor.withTenantId(Mockito.anyString(), Mockito.any(java.util.function.Supplier.class)))
            .thenAnswer(invocation -> invocation.<java.util.function.Supplier<?>>getArgument(1).get());
        blockingExecutor = Executors.newSingleThreadExecutor();
        executor = new AiBackedInboxSidebarRefreshExecutor(
            insightGenerationService,
            suggestionGenerationService,
            Mockito.mock(InboxConversationService.class),
            Mockito.mock(InboxSidebarSnapshotStore.class),
            Mockito.mock(JuziWecomAccountBindingRepository.class),
            Mockito.mock(JuziAgentBindingService.class),
            tenantContextAccessor,
            blockingExecutor
        );
    }

    @AfterEach
    void tearDown() {
        blockingExecutor.shutdownNow();
    }

    @Test
    void refreshShouldReturnBeforeSlowInsightGenerationCompletes() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Mockito.when(insightGenerationService.generate(Mockito.any())).thenAnswer(invocation -> {
            started.countDown();
            assertTrue(release.await(2, TimeUnit.SECONDS));
            return InboxSidebarInsightGenerationService.GenerationResult.ready(
                "{\"summary\":\"ready\"}",
                "provider-a",
                "model-a",
                1_750_000_000_000L,
                null
            );
        });

        long startedAt = System.nanoTime();
        var stage = executor.refresh(new InboxSidebarRefreshExecutor.RefreshRequest(
            "tenant-a",
            "conversation-1",
            "customer-1",
            InboxSidebarRefreshSection.INSIGHT,
            "insight-rev-1"
        ));
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);

        assertTrue(started.await(1, TimeUnit.SECONDS));
        assertTrue(elapsedMs < 200, "refresh() should hand work off-thread instead of blocking on generation");
        assertFalse(stage.toCompletableFuture().isDone());

        release.countDown();

        InboxSidebarRefreshExecutor.RefreshOutcome outcome = stage.toCompletableFuture().get(2, TimeUnit.SECONDS);
        assertEquals(InboxSidebarRefreshExecutor.Status.READY, outcome.status());
        assertEquals("{\"summary\":\"ready\"}", outcome.payloadJson());
    }
}
