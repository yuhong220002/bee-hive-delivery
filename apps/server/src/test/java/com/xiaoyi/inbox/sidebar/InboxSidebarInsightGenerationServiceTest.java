package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.aimodel.dto.AiInvokeResponse;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.service.AiConfigRegistry;
import com.xiaoyi.aimodel.service.AiConfigSnapshot;
import com.xiaoyi.aimodel.service.AiInvokeService;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxCustomerProfileService;
import com.xiaoyi.juzi.config.InternalAiProperties;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InboxSidebarInsightGenerationServiceTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    private InboxConversationService inboxConversationService;
    private InboxCustomerProfileService inboxCustomerProfileService;
    private ChatMessageRepository chatMessageRepository;
    private TenantContextAccessor tenantContextAccessor;
    private JuziWecomAccountBindingRepository juziWecomAccountBindingRepository;
    private JuziAgentBindingService juziAgentBindingService;
    private AiConfigRegistry aiConfigRegistry;
    private AiInvokeService aiInvokeService;
    private InternalAiProperties properties;
    private InboxSidebarInsightGenerationService service;

    @BeforeEach
    void setUp() {
        inboxConversationService = Mockito.mock(InboxConversationService.class);
        inboxCustomerProfileService = Mockito.mock(InboxCustomerProfileService.class);
        chatMessageRepository = Mockito.mock(ChatMessageRepository.class);
        tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        juziWecomAccountBindingRepository = Mockito.mock(JuziWecomAccountBindingRepository.class);
        juziAgentBindingService = Mockito.mock(JuziAgentBindingService.class);
        aiConfigRegistry = new AiConfigRegistry();
        aiInvokeService = Mockito.mock(AiInvokeService.class);
        properties = new InternalAiProperties();
        properties.setDefaultModelCode("deepseek-chat");

        when(tenantContextAccessor.withTenantId(eq("tenant-a"), any(java.util.function.Supplier.class)))
            .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        service = new InboxSidebarInsightGenerationService(
            inboxConversationService,
            inboxCustomerProfileService,
            chatMessageRepository,
            new SidebarRefreshEligibilityService(),
            tenantContextAccessor,
            juziWecomAccountBindingRepository,
            juziAgentBindingService,
            aiConfigRegistry,
            aiInvokeService,
            properties,
            objectMapper,
            () -> 1_750_000_000_000L
        );
    }

    @Test
    void shouldGenerateSchemaValidJsonFromCompactContext() throws Exception {
        when(inboxConversationService.getByConversationKey("conv-1")).thenReturn(buildConversation("bot-1"));
        when(inboxCustomerProfileService.getByCustomerKey("customer-1")).thenReturn(buildProfile());
        when(chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc("conv-1", "tenant-a"))
            .thenReturn(buildMessageHistory());

        JuziWecomAccountBinding wecomBinding = new JuziWecomAccountBinding();
        wecomBinding.setId("binding-1");
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId("tenant-a", "bot-1")).thenReturn(Optional.of(wecomBinding));

        JuziAgentBinding routeBinding = new JuziAgentBinding();
        routeBinding.setProviderCode("provider-route");
        routeBinding.setModelCode("model-route");
        when(juziAgentBindingService.findEnabledByBindingId("binding-1")).thenReturn(Optional.of(routeBinding));

        when(aiInvokeService.invokeMessages(eq("tenant-a"), eq("provider-route"), eq("model-route"), any(), eq(0.1d), eq(Map.of())))
            .thenReturn(new AiInvokeResponse("model-route", "provider-route", """
                {"mood":"urgent","intent":"logistics","stage":"fulfillment","summary":"客户在催发货，需要尽快确认物流进度，另外这是一段会被裁剪的超长摘要超长摘要超长摘要","riskFlags":["delivery_risk","delivery_risk"],"reasonQuotes":["什么时候发货","明天还能到吗这句会被截断"]}
                """));

        InboxSidebarInsightGenerationService.GenerationResult result = service.generate(
            new InboxSidebarInsightGenerationService.GenerationRequest("tenant-a", "conv-1", "customer-1")
        );

        assertTrue(result.success());
        assertEquals("provider-route", result.providerCode());
        assertEquals("model-route", result.modelCode());

        JsonNode payload = objectMapper.readTree(result.payloadJson());
        assertEquals("urgent", payload.path("mood").asText());
        assertEquals("logistics", payload.path("intent").asText());
        assertEquals("fulfillment", payload.path("stage").asText());
        assertTrue(payload.path("summary").asText().length() <= 80);
        assertEquals(1, payload.path("riskFlags").size());
        assertEquals("delivery_risk", payload.path("riskFlags").get(0).asText());
        assertEquals(2, payload.path("reasonQuotes").size());
        assertTrue(payload.path("reasonQuotes").get(1).asText().length() <= 24);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<dev.langchain4j.data.message.ChatMessage>> messagesCaptor = ArgumentCaptor.forClass(List.class);
        verify(aiInvokeService).invokeMessages(eq("tenant-a"), eq("provider-route"), eq("model-route"), messagesCaptor.capture(), eq(0.1d), eq(Map.of()));
        assertEquals(2, messagesCaptor.getValue().size());
        assertTrue(messagesCaptor.getValue().get(1) instanceof UserMessage);

        JsonNode context = objectMapper.readTree(((UserMessage) messagesCaptor.getValue().get(1)).singleText());
        assertEquals(InboxSidebarInsightGenerationService.PROMPT_VERSION, context.path("promptVersion").asText());
        assertTrue(context.path("currentTime").asText().contains("2025"));
        assertTrue(context.path("eligibleCustomerMessages").size() <= 8);
        assertEquals(2, context.path("recentOutboundMessages").size());
        assertEquals("客户A", context.path("profile").path("displayName").asText());
        assertTrue(context.path("profile").has("tags"));
        assertFalse(context.path("profile").has("avatar"));
        assertFalse(context.path("profile").has("mood"));
        String eligibleCustomerMessagesJson = context.path("eligibleCustomerMessages").toString();
        assertTrue(eligibleCustomerMessagesJson.contains("什么时候发货"));
        assertTrue(eligibleCustomerMessagesJson.contains("能不能今天就发出来"));
        assertFalse(eligibleCustomerMessagesJson.contains("OK"));
        assertEquals("已经帮您催仓库了", context.path("recentOutboundMessages").get(0).asText());
    }

    @Test
    void shouldFailClosedOnInvalidJson() {
        prepareFallbackContext();
        when(aiInvokeService.invokeMessages(eq("tenant-a"), eq("provider-default"), eq("deepseek-chat"), any(), eq(0.1d), eq(Map.of())))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "provider-default", "not-json"));

        InboxSidebarInsightGenerationService.GenerationResult result = service.generate(
            new InboxSidebarInsightGenerationService.GenerationRequest("tenant-a", "conv-1", "customer-1")
        );

        assertFalse(result.success());
        assertEquals(null, result.payloadJson());
    }

    @Test
    void shouldFailClosedWhenSchemaContainsIllegalValues() {
        prepareFallbackContext();
        when(aiInvokeService.invokeMessages(eq("tenant-a"), eq("provider-default"), eq("deepseek-chat"), any(), eq(0.1d), eq(Map.of())))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "provider-default", """
                {"mood":"happy","intent":"logistics","stage":"fulfillment","summary":"ok","riskFlags":["delivery_risk"],"reasonQuotes":["a","b","c"]}
                """));

        InboxSidebarInsightGenerationService.GenerationResult result = service.generate(
            new InboxSidebarInsightGenerationService.GenerationRequest("tenant-a", "conv-1", "customer-1")
        );

        assertFalse(result.success());
    }

    @Test
    void shouldFallbackToSystemDefaultModelWhenJuziRouteUnavailable() {
        prepareFallbackContext();
        when(aiInvokeService.invokeMessages(eq("tenant-a"), eq("provider-default"), eq("deepseek-chat"), any(), eq(0.1d), eq(Map.of())))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "provider-default", """
                {"mood":"neutral","intent":"other","stage":"unknown","summary":"信息不足，先保持中性判断","riskFlags":[],"reasonQuotes":[]}
                """));

        InboxSidebarInsightGenerationService.GenerationResult result = service.generate(
            new InboxSidebarInsightGenerationService.GenerationRequest("tenant-a", "conv-1", "customer-1")
        );

        assertTrue(result.success());
        verify(aiInvokeService).invokeMessages(eq("tenant-a"), eq("provider-default"), eq("deepseek-chat"), any(), eq(0.1d), eq(Map.of()));
    }

    private void prepareFallbackContext() {
        when(inboxConversationService.getByConversationKey("conv-1")).thenReturn(buildConversation("bot-missing"));
        when(inboxCustomerProfileService.getByCustomerKey("customer-1")).thenReturn(buildProfile());
        when(chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc("conv-1", "tenant-a"))
            .thenReturn(buildMessageHistory().subList(0, 4));
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId("tenant-a", "bot-missing")).thenReturn(Optional.empty());
        aiConfigRegistry.replace(buildConfigSnapshot());
    }

    private AiConfigSnapshot buildConfigSnapshot() {
        AiProvider provider = new AiProvider();
        provider.setProviderCode("provider-default");
        provider.setStatus(AiConfigStatus.ENABLED);

        AiModel model = new AiModel();
        model.setProviderCode("provider-default");
        model.setModelCode("deepseek-chat");
        model.setStatus(AiConfigStatus.ENABLED);

        AiProviderAuth auth = new AiProviderAuth();
        auth.setProviderCode("provider-default");
        auth.setStatus(AiConfigStatus.ENABLED);

        Map<String, AiProvider> providers = Map.of("provider-default", provider);
        Map<String, AiModel> models = Map.of(AiConfigSnapshot.modelKey("provider-default", "deepseek-chat"), model);
        Map<String, Map<String, AiProviderAuth>> auths = Map.of(TenantConstants.SYSTEM_TENANT_ID, Map.of("provider-default", auth));
        return new AiConfigSnapshot(providers, models, auths);
    }

    private InboxConversation buildConversation(String botId) {
        InboxConversation conversation = new InboxConversation();
        conversation.setConversationKey("conv-1");
        conversation.setCustomerKey("customer-1");
        conversation.setBotId(botId);
        return conversation;
    }

    private InboxCustomerProfile buildProfile() {
        InboxCustomerProfile profile = new InboxCustomerProfile();
        profile.setDisplayName("客户A");
        profile.setAvatar("https://avatar");
        profile.setTagsJson("[\"高意向\",\"老客\"]");
        profile.setLevel("vip");
        profile.setMood("negative");
        profile.setIntent("refund");
        profile.setStage("after_sales");
        profile.setStatus("ACTIVE");
        return profile;
    }

    private List<ChatMessage> buildMessageHistory() {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(outbound("out-2", 20L, "还在核实物流"));
        messages.add(outbound("out-1", 10L, "已经帮您催仓库了"));
        messages.add(inbound("in-10", 9L, "能不能今天就发出来"));
        messages.add(inbound("in-9", 8L, "明天还能到吗"));
        messages.add(inbound("in-8", 7L, "我已经等了好几天了"));
        messages.add(inbound("in-7", 6L, "什么时候发货"));
        messages.add(inbound("in-6", 5L, "物流单号有了吗"));
        messages.add(inbound("in-5", 4L, "怎么还没动静"));
        messages.add(inbound("in-4", 3L, "今天能给答复吗"));
        messages.add(inbound("in-3", 2L, "麻烦快一点"));
        messages.add(inbound("in-2", 1L, "OK"));
        return messages;
    }

    private ChatMessage inbound(String id, Long occurredAt, String text) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(ChatSenderRole.CUSTOMER);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(text);
        message.setOccurredAt(occurredAt);
        message.setRecalled(false);
        return message;
    }

    private ChatMessage outbound(String id, Long occurredAt, String text) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setDirection(ChatMessageDirection.OUTBOUND);
        message.setSenderRole(ChatSenderRole.AGENT);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(text);
        message.setOccurredAt(occurredAt);
        message.setRecalled(false);
        return message;
    }
}
