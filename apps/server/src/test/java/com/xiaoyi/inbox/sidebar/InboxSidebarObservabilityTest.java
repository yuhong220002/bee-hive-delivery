package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.aimodel.dto.AiInvokeResponse;
import com.xiaoyi.aimodel.dto.AiUsageMetadata;
import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.service.AgentExecutionService;
import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.aimodel.service.AiAgentToolGrantService;
import com.xiaoyi.aimodel.service.AiConfigRegistry;
import com.xiaoyi.aimodel.service.AiInvokeService;
import com.xiaoyi.aimodel.service.AiModelResolverService;
import com.xiaoyi.aimodel.service.AiPersonaService;
import com.xiaoyi.aimodel.service.AiProviderAuthService;
import com.xiaoyi.aimodel.service.AiReplyStyleService;
import com.xiaoyi.aimodel.tools.ToolRegistry;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxCustomerProfileService;
import com.xiaoyi.juzi.config.InternalAiProperties;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InboxSidebarObservabilityTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AuditService auditService;
    @Mock
    private InboxConversationService inboxConversationService;
    @Mock
    private InboxCustomerProfileService inboxCustomerProfileService;
    @Mock
    private ChatMessageRepository chatMessageRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private JuziWecomAccountBindingRepository juziWecomAccountBindingRepository;
    @Mock
    private JuziAgentBindingService juziAgentBindingService;
    @Mock
    private AiAgentService aiAgentService;
    @Mock
    private AiPersonaService aiPersonaService;
    @Mock
    private AiReplyStyleService aiReplyStyleService;
    @Mock
    private AiAgentToolGrantService aiAgentToolGrantService;
    @Mock
    private AiInvokeService aiInvokeService;
    @Mock
    private AiModelResolverService aiModelResolverService;
    @Mock
    private AiProviderAuthService aiProviderAuthService;
    @Mock
    private ToolRegistry toolRegistry;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-a");
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId(any(), any())).thenReturn(Optional.empty());
    }

    @Test
    void shouldEmitMetricsForHitSkipFailureAndDuration() {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        InboxSidebarObservabilityService observability = new InboxSidebarObservabilityService(meterRegistry, auditService, objectMapper);
        InMemorySnapshotStore snapshotStore = new InMemorySnapshotStore();
        ControlledRefreshExecutor refreshExecutor = new ControlledRefreshExecutor();
        AtomicLong now = new AtomicLong(1_750_000_000_000L);
        InboxSidebarRefreshCoordinator coordinator = new InboxSidebarRefreshCoordinator(
            new SidebarRefreshEligibilityService(),
            new SidebarRevisionKeyService(),
            snapshotStore,
            refreshExecutor,
            observability,
            () -> now.getAndAdd(25L)
        );
        InboxSidebarRealtimeService realtimeService = new InboxSidebarRealtimeService(
            inboxConversationService,
            inboxCustomerProfileService,
            chatMessageRepository,
            new SidebarRefreshEligibilityService(),
            new SidebarRevisionKeyService(),
            coordinator,
            observability,
            juziWecomAccountBindingRepository,
            juziAgentBindingService,
            aiAgentService,
            tenantContextAccessor
        );

        InboxConversation claimedConversation = buildConversation("conv-1", "customer-1", InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-1");
        when(inboxConversationService.getByConversationKey("conv-1")).thenReturn(claimedConversation);
        when(inboxCustomerProfileService.getByCustomerKey("customer-1")).thenReturn(null);
        when(chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc("conv-1", "tenant-a"))
            .thenReturn(List.of(outbound("out-1", "已经在帮您催了"), inbound("in-1", "什么时候发货")));

        InboxSidebarSnapshot cachedSnapshot = new InboxSidebarSnapshot();
        cachedSnapshot.setTenantId("tenant-a");
        cachedSnapshot.setConversationKey("conv-1");
        cachedSnapshot.setCustomerKey("customer-1");
        cachedSnapshot.setClaimState(InboxSidebarClaimState.CLAIMED);
        cachedSnapshot.setInsightRevisionKey("insight-cache-rev");
        cachedSnapshot.setSuggestionRevisionKey("suggestion-cache-rev");
        cachedSnapshot.setInsightStatus(InboxSidebarInsightState.READY);
        cachedSnapshot.setSuggestionStatus(InboxSidebarSuggestedRepliesState.READY);
        snapshotStore.save(cachedSnapshot);

        realtimeService.fetchSnapshot("conv-1");

        coordinator.onMeaningfulInboundMessage(
            inbound("in-low", "OK"),
            new InboxSidebarRefreshCoordinator.RefreshContext(
                "tenant-a",
                "conv-low",
                "customer-low",
                claimedConversation,
                "insight-skip-rev",
                "suggestion-skip-rev"
            )
        );

        coordinator.onProfileVersionChanged(
            new InboxSidebarRefreshCoordinator.ProfileVersionChangeContext(
                "tenant-a",
                "conv-insight-fail",
                "customer-1",
                claimedConversation,
                "insight-fail-rev"
            )
        );

        InboxConversation unclaimedConversation = buildConversation("conv-2", "customer-2", InboxServiceMode.AI, null, null);
        when(inboxConversationService.getByConversationKey("conv-suggestion-skip")).thenReturn(unclaimedConversation);
        when(inboxCustomerProfileService.getByCustomerKey("customer-2")).thenReturn(null);
        when(chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc("conv-2", "tenant-a"))
            .thenReturn(List.of(outbound("out-2", "这里先帮您确认"), inbound("in-2", "什么时候处理")));
        realtimeService.refreshSuggestions("conv-suggestion-skip");

        coordinator.refreshSuggestionsManually(
            new InboxSidebarRefreshCoordinator.RefreshContext(
                "tenant-a",
                "conv-suggestion-fail",
                "customer-1",
                claimedConversation,
                "insight-claimed-rev",
                "suggestion-fail-rev"
            )
        );

        refreshExecutor.complete(0, InboxSidebarRefreshExecutor.RefreshOutcome.failed("insight_failed", "provider-a/model-a", null));
        refreshExecutor.complete(1, InboxSidebarRefreshExecutor.RefreshOutcome.failed("suggestion_failed", "provider-b/model-b", null));

        assertEquals(1.0d, meterRegistry.get("xy_sidebar_insight_requests_total").counter().count());
        assertEquals(1.0d, meterRegistry.get("xy_sidebar_insight_cache_hits_total").counter().count());
        assertEquals(1.0d, meterRegistry.get("xy_sidebar_insight_skipped_total").counter().count());
        assertEquals(1.0d, meterRegistry.get("xy_sidebar_insight_failures_total").counter().count());

        assertEquals(1.0d, meterRegistry.get("xy_sidebar_suggestions_requests_total").counter().count());
        assertEquals(1.0d, meterRegistry.get("xy_sidebar_suggestions_cache_hits_total").counter().count());
        assertEquals(1.0d, meterRegistry.get("xy_sidebar_suggestions_skipped_total").counter().count());
        assertEquals(1.0d, meterRegistry.get("xy_sidebar_suggestions_failures_total").counter().count());

        assertEquals(1L, meterRegistry.get("xy_sidebar_generation_duration_ms").tag("section", "insight").timer().count());
        assertEquals(1L, meterRegistry.get("xy_sidebar_generation_duration_ms").tag("section", "suggestions").timer().count());
    }

    @Test
    void shouldCaptureFallbackUsageWhenProviderUsageUnavailable() {
        InternalAiProperties properties = new InternalAiProperties();
        properties.setDefaultSystemPrompt("default");
        properties.setDefaultTemperature(0.7);
        properties.setDefaultMaxTokens(1024);
        properties.setDefaultMaxHistoryMessages(20);
        properties.setFallbackErrorMessage("fallback");

        AgentExecutionService agentExecutionService = new AgentExecutionService(
            aiAgentService,
            aiPersonaService,
            aiReplyStyleService,
            aiAgentToolGrantService,
            aiInvokeService,
            aiModelResolverService,
            aiProviderAuthService,
            toolRegistry,
            properties
        );

        AiAgent agent = new AiAgent();
        agent.setId("agent-1");
        agent.setPersonaId("persona-1");
        agent.setReplyStyleId("style-1");
        when(aiAgentService.getById("agent-1")).thenReturn(agent);

        AiPersona persona = new AiPersona();
        persona.setId("persona-1");
        persona.setSystemPrompt("sys");
        persona.setTemperature(BigDecimal.valueOf(0.4));
        persona.setMaxTokens(256);
        persona.setMaxHistoryMessages(8);
        when(aiPersonaService.getById("persona-1")).thenReturn(persona);

        AiReplyStyle replyStyle = new AiReplyStyle();
        replyStyle.setId("style-1");
        replyStyle.setStylePrompt("使用稳定、克制的语气");
        when(aiReplyStyleService.getById("style-1")).thenReturn(replyStyle);

        AiUsageMetadata usage = AiUsageMetadata.unavailable(128, 42, 3);
        when(aiInvokeService.invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap()))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "provider-a", "建议客户先确认订单号", usage));

        AgentExecutionService.AgentExecutionResult result = agentExecutionService.executeStyleOnly(
            new AgentExecutionService.AgentExecutionRequest(
                "tenant-a",
                "agent-1",
                "provider-a",
                "deepseek-chat",
                "conv-1",
                "INBOX_SIDEBAR",
                null,
                null,
                "请给我一条建议",
                "{\"summary\":\"客户在催发货\"}",
                List.of(
                    Map.of("role", "assistant", "content", "您好，这边已收到"),
                    Map.of("role", "user", "content", "什么时候发货"),
                    Map.of("role", "user", "content", "能不能快点")
                )
            )
        );

        assertNotNull(result.usage());
        assertNull(result.usage().inputTokens());
        assertNull(result.usage().outputTokens());
        assertEquals(128, result.usage().promptChars());
        assertEquals(42, result.usage().responseChars());
        assertEquals(3, result.usage().historyMessageCount());
    }

    @Test
    void shouldRedactSensitiveLogs() throws Exception {
        InternalAiProperties properties = new InternalAiProperties();
        properties.setDefaultSystemPrompt("default");
        properties.setDefaultTemperature(0.7);
        properties.setDefaultMaxTokens(1024);
        properties.setDefaultMaxHistoryMessages(20);
        properties.setFallbackErrorMessage("fallback");

        AgentExecutionService service = new AgentExecutionService(
            aiAgentService,
            aiPersonaService,
            aiReplyStyleService,
            aiAgentToolGrantService,
            aiInvokeService,
            aiModelResolverService,
            aiProviderAuthService,
            toolRegistry,
            properties
        );

        AiAgent agent = new AiAgent();
        agent.setId("agent-1");
        agent.setPersonaId("persona-1");
        agent.setReplyStyleId("style-1");
        when(aiAgentService.getById("agent-1")).thenReturn(agent);

        AiPersona persona = new AiPersona();
        persona.setId("persona-1");
        persona.setSystemPrompt("sys");
        persona.setTemperature(BigDecimal.valueOf(0.4));
        persona.setMaxTokens(256);
        persona.setMaxHistoryMessages(8);
        when(aiPersonaService.getById("persona-1")).thenReturn(persona);

        AiReplyStyle replyStyle = new AiReplyStyle();
        replyStyle.setId("style-1");
        replyStyle.setStylePrompt("使用稳定、克制的语气");
        when(aiReplyStyleService.getById("style-1")).thenReturn(replyStyle);

        when(aiInvokeService.invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap()))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "provider-a", "建议客户先确认订单信息", AiUsageMetadata.unavailable(64, 12, 1)));

        LogCapture capture = attachInfoCapture(AgentExecutionService.class);
        try {
            service.executeStyleOnly(new AgentExecutionService.AgentExecutionRequest(
                "tenant-a",
                "agent-1",
                "provider-a",
                "deepseek-chat",
                "conv-1",
                "INBOX_SIDEBAR",
                null,
                null,
                "客户原文：我要退款，手机号13812345678，微信号wx_customer_01",
                "{\"rawText\":\"客户原文：我要退款，手机号13812345678，微信号wx_customer_01\",\"prompt\":\"完整 prompt\"}",
                List.of(Map.of("role", "user", "content", "客户原文：我要退款，手机号13812345678，微信号wx_customer_01"))
            ));
        } finally {
            capture.close();
        }

        String joinedLogs = String.join("\n", capture.messages());
        assertFalse(joinedLogs.contains("13812345678"));
        assertFalse(joinedLogs.contains("wx_customer_01"));
        assertFalse(joinedLogs.contains("客户原文：我要退款"));
        assertFalse(joinedLogs.contains("完整 prompt"));
        assertTrue(joinedLogs.contains("agent style-only execution"));
    }

    @Test
    void shouldAuditManualRefresh() throws Exception {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        InboxSidebarObservabilityService observability = new InboxSidebarObservabilityService(meterRegistry, auditService, objectMapper);
        InMemorySnapshotStore snapshotStore = new InMemorySnapshotStore();
        InboxSidebarRefreshCoordinator coordinator = new InboxSidebarRefreshCoordinator(
            new SidebarRefreshEligibilityService(),
            new SidebarRevisionKeyService(),
            snapshotStore,
            new InboxSidebarRefreshExecutor.Noop(),
            observability,
            () -> 1_750_000_000_000L
        );
        InboxSidebarRealtimeService realtimeService = new InboxSidebarRealtimeService(
            inboxConversationService,
            inboxCustomerProfileService,
            chatMessageRepository,
            new SidebarRefreshEligibilityService(),
            new SidebarRevisionKeyService(),
            coordinator,
            observability,
            juziWecomAccountBindingRepository,
            juziAgentBindingService,
            aiAgentService,
            tenantContextAccessor
        );

        InboxConversation claimedConversation = buildConversation("conv-1", "customer-1", InboxServiceMode.MANUAL, 1_800_000_000_000L, "agent-1");
        when(inboxConversationService.getByConversationKey("conv-1")).thenReturn(claimedConversation);
        when(inboxCustomerProfileService.getByCustomerKey("customer-1")).thenReturn(new InboxCustomerProfile());
        when(chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc("conv-1", "tenant-a"))
            .thenReturn(List.of(outbound("out-1", "已经帮您催仓库了"), inbound("in-1", "什么时候发货")));

        realtimeService.refreshInsight("conv-1", "operator-7");
        realtimeService.refreshSuggestions("conv-1", "operator-7");

        ArgumentCaptor<String> actorIdCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> actorTypeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<AuditAction> actionCaptor = ArgumentCaptor.forClass(AuditAction.class);
        ArgumentCaptor<String> targetTypeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> targetIdCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> statusCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);

        verify(auditService, Mockito.times(2)).record(
            actorIdCaptor.capture(),
            actorTypeCaptor.capture(),
            actionCaptor.capture(),
            targetTypeCaptor.capture(),
            targetIdCaptor.capture(),
            statusCaptor.capture(),
            payloadCaptor.capture(),
            eq(null)
        );

        assertEquals(List.of("operator-7", "operator-7"), actorIdCaptor.getAllValues());
        assertEquals(List.of("USER", "USER"), actorTypeCaptor.getAllValues());
        assertEquals(List.of(AuditAction.UPDATE, AuditAction.UPDATE), actionCaptor.getAllValues());
        assertEquals(List.of("INBOX_SIDEBAR_MANUAL_REFRESH", "INBOX_SIDEBAR_MANUAL_REFRESH"), targetTypeCaptor.getAllValues());
        assertEquals(List.of("conv-1", "conv-1"), targetIdCaptor.getAllValues());
        assertEquals(List.of("SUCCESS", "SUCCESS"), statusCaptor.getAllValues());

        List<Map<String, Object>> payloads = new ArrayList<>();
        for (String payload : payloadCaptor.getAllValues()) {
            payloads.add(objectMapper.readValue(payload, new TypeReference<>() {}));
        }
        assertEquals("tenant-a", payloads.get(0).get("tenantId"));
        assertEquals("operator-7", payloads.get(0).get("operatorId"));
        assertEquals("conv-1", payloads.get(0).get("conversationKey"));
        assertEquals("insight", payloads.get(0).get("section"));
        assertEquals("manual_refresh", payloads.get(0).get("action"));
        assertNotNull(payloads.get(0).get("basedOnRevisionKey"));
        assertNotNull(payloads.get(0).get("createdAt"));

        assertEquals("suggestions", payloads.get(1).get("section"));
        assertEquals("manual_refresh", payloads.get(1).get("action"));
        assertNotNull(payloads.get(1).get("basedOnRevisionKey"));
        assertNotNull(payloads.get(1).get("createdAt"));
    }

    private InboxConversation buildConversation(
        String conversationKey,
        String customerKey,
        InboxServiceMode serviceMode,
        Long manualTakeoverUntil,
        String assignedAgentId
    ) {
        InboxConversation conversation = new InboxConversation();
        conversation.setConversationKey(conversationKey);
        conversation.setCustomerKey(customerKey);
        conversation.setBotId("bot-1");
        conversation.setServiceMode(serviceMode);
        conversation.setManualTakeoverUntil(manualTakeoverUntil);
        conversation.setAssignedAgentId(assignedAgentId);
        return conversation;
    }

    private ChatMessage inbound(String id, String text) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(ChatSenderRole.CUSTOMER);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(text);
        message.setRecalled(false);
        return message;
    }

    private ChatMessage outbound(String id, String text) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setDirection(ChatMessageDirection.OUTBOUND);
        message.setSenderRole(ChatSenderRole.AGENT);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(text);
        message.setRecalled(false);
        return message;
    }

    private static final class InMemorySnapshotStore implements InboxSidebarSnapshotStore {
        private final Map<String, InboxSidebarSnapshot> snapshots = new LinkedHashMap<>();

        @Override
        public InboxSidebarSnapshot find(String tenantId, String conversationKey) {
            return snapshots.get(tenantId + "::" + conversationKey);
        }

        @Override
        public InboxSidebarSnapshot save(InboxSidebarSnapshot snapshot) {
            snapshots.put(snapshot.getTenantId() + "::" + snapshot.getConversationKey(), snapshot);
            return snapshot;
        }

        @Override
        public boolean tryAcquireRefreshLease(
            String tenantId,
            String conversationKey,
            InboxSidebarRefreshSection section,
            String revisionKey,
            String ownerToken,
            long leaseUntil,
            long now
        ) {
            InboxSidebarSnapshot snapshot = find(tenantId, conversationKey);
            if (snapshot == null || revisionKey == null) {
                return false;
            }
            if (section == InboxSidebarRefreshSection.INSIGHT) {
                if (!revisionKey.equals(snapshot.getInsightRevisionKey())) {
                    return false;
                }
                snapshot.setInsightRefreshOwner(ownerToken);
                snapshot.setInsightRefreshLeaseUntil(leaseUntil);
                return true;
            }
            if (!revisionKey.equals(snapshot.getSuggestionRevisionKey())) {
                return false;
            }
            snapshot.setSuggestionRefreshOwner(ownerToken);
            snapshot.setSuggestionRefreshLeaseUntil(leaseUntil);
            return true;
        }

        @Override
        public void releaseRefreshLease(
            String tenantId,
            String conversationKey,
            InboxSidebarRefreshSection section,
            String revisionKey,
            String ownerToken
        ) {
            InboxSidebarSnapshot snapshot = find(tenantId, conversationKey);
            if (snapshot == null || revisionKey == null) {
                return;
            }
            if (section == InboxSidebarRefreshSection.INSIGHT
                && revisionKey.equals(snapshot.getInsightRevisionKey())
                && ownerToken.equals(snapshot.getInsightRefreshOwner())) {
                snapshot.setInsightRefreshOwner(null);
                snapshot.setInsightRefreshLeaseUntil(null);
                return;
            }
            if (section == InboxSidebarRefreshSection.SUGGESTIONS
                && revisionKey.equals(snapshot.getSuggestionRevisionKey())
                && ownerToken.equals(snapshot.getSuggestionRefreshOwner())) {
                snapshot.setSuggestionRefreshOwner(null);
                snapshot.setSuggestionRefreshLeaseUntil(null);
            }
        }

        @Override
        public boolean hasActiveRefreshLease(
            String tenantId,
            String conversationKey,
            InboxSidebarRefreshSection section,
            String revisionKey,
            long now
        ) {
            InboxSidebarSnapshot snapshot = find(tenantId, conversationKey);
            if (snapshot == null || revisionKey == null) {
                return false;
            }
            if (section == InboxSidebarRefreshSection.INSIGHT) {
                return revisionKey.equals(snapshot.getInsightRevisionKey())
                    && snapshot.getInsightRefreshOwner() != null
                    && snapshot.getInsightRefreshLeaseUntil() != null
                    && snapshot.getInsightRefreshLeaseUntil() >= now;
            }
            return revisionKey.equals(snapshot.getSuggestionRevisionKey())
                && snapshot.getSuggestionRefreshOwner() != null
                && snapshot.getSuggestionRefreshLeaseUntil() != null
                && snapshot.getSuggestionRefreshLeaseUntil() >= now;
        }
    }

    private static final class ControlledRefreshExecutor implements InboxSidebarRefreshExecutor {
        private final List<CompletableFuture<RefreshOutcome>> futures = new ArrayList<>();

        @Override
        public CompletionStage<RefreshOutcome> refresh(RefreshRequest request) {
            CompletableFuture<RefreshOutcome> future = new CompletableFuture<>();
            futures.add(future);
            return future;
        }

        void complete(int index, RefreshOutcome outcome) {
            futures.get(index).complete(outcome);
        }
    }

    private LogCapture attachInfoCapture(Class<?> loggerType) throws Exception {
        Object logger = LoggerFactory.getLogger(loggerType);
        Class<?> loggerClass = Class.forName("ch.qos.logback.classic.Logger");
        Class<?> levelClass = Class.forName("ch.qos.logback.classic.Level");
        Class<?> appenderClass = Class.forName("ch.qos.logback.core.Appender");
        Class<?> listAppenderClass = Class.forName("ch.qos.logback.core.read.ListAppender");

        Object originalLevel = loggerClass.getMethod("getLevel").invoke(logger);
        Object infoLevel = levelClass.getField("INFO").get(null);
        Object appender = listAppenderClass.getConstructor().newInstance();
        listAppenderClass.getMethod("start").invoke(appender);
        loggerClass.getMethod("addAppender", appenderClass).invoke(logger, appender);
        loggerClass.getMethod("setLevel", levelClass).invoke(logger, infoLevel);
        return new LogCapture(logger, appender, originalLevel);
    }

    private static final class LogCapture implements AutoCloseable {
        private final Object logger;
        private final Object appender;
        private final Object originalLevel;

        private LogCapture(Object logger, Object appender, Object originalLevel) {
            this.logger = logger;
            this.appender = appender;
            this.originalLevel = originalLevel;
        }

        List<String> messages() throws Exception {
            @SuppressWarnings("unchecked")
            List<Object> events = (List<Object>) appender.getClass().getField("list").get(appender);
            List<String> messages = new ArrayList<>();
            for (Object event : events) {
                messages.add((String) event.getClass().getMethod("getFormattedMessage").invoke(event));
            }
            return messages;
        }

        @Override
        public void close() throws Exception {
            Class<?> loggerClass = Class.forName("ch.qos.logback.classic.Logger");
            Class<?> levelClass = Class.forName("ch.qos.logback.classic.Level");
            Class<?> appenderClass = Class.forName("ch.qos.logback.core.Appender");
            loggerClass.getMethod("detachAppender", appenderClass).invoke(logger, appender);
            loggerClass.getMethod("setLevel", levelClass).invoke(logger, originalLevel);
        }
    }
}
