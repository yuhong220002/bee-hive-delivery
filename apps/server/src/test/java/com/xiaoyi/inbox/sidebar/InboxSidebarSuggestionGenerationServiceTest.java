package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.aimodel.service.AgentExecutionService;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import com.xiaoyi.inbox.repository.InboxCustomerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InboxSidebarSuggestionGenerationServiceTest {
    @Mock
    private AgentExecutionService agentExecutionService;
    @Mock
    private ChatMessageRepository chatMessageRepository;
    @Mock
    private InboxCustomerProfileRepository inboxCustomerProfileRepository;

    private ObjectMapper objectMapper;
    private SidebarSuggestionGenerationService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        objectMapper = new ObjectMapper();
        service = new SidebarSuggestionGenerationService(
            agentExecutionService,
            chatMessageRepository,
            inboxCustomerProfileRepository,
            new SidebarRefreshEligibilityService(),
            objectMapper
        );
    }

    @Test
    void shouldReturnHiddenAndSkipModelWhenConversationIsUnclaimed() {
        SidebarSuggestionGenerationService.GenerationResult result = service.generate(new SidebarSuggestionGenerationService.GenerationRequest(
            "tenant-a",
            "conv-1",
            "customer-1",
            InboxSidebarClaimState.UNCLAIMED,
            "agent-1",
            "provider-a",
            "model-a",
            "{\"summary\":\"客户在催发货\"}"
        ));

        assertEquals(InboxSidebarSuggestedRepliesState.HIDDEN, result.state());
        assertEquals("[]", result.payloadJson());
        assertNull(result.failureReason());
        verify(agentExecutionService, never()).executeStyleOnly(any());
        verify(chatMessageRepository, never()).findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc(any(), any());
    }

    @Test
    void shouldBuildPromptContextAndNormalizeSuggestionsForClaimedConversation() throws Exception {
        when(chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc("conv-1", "tenant-a"))
            .thenReturn(List.of(
                outbound(ChatSenderRole.AGENT, "这边先帮您核对订单信息"),
                inboundCustomer("请问订单什么时候发货？我比较着急"),
                inboundCustomer("OK")
            ));

        InboxCustomerProfile profile = new InboxCustomerProfile();
        profile.setCustomerKey("customer-1");
        profile.setDisplayName("张三");
        profile.setTagsJson("[\"高意向\",\"老客\"]");
        profile.setLevel("VIP");
        profile.setMood("急躁");
        profile.setIntent("催发货");
        profile.setStage("下单后");
        profile.setStatus("ACTIVE");
        when(inboxCustomerProfileRepository.findByCustomerKeyAndTenantId("customer-1", "tenant-a"))
            .thenReturn(Optional.of(profile));

        when(agentExecutionService.executeStyleOnly(any())).thenReturn(AgentExecutionService.AgentExecutionResult.success(
            List.of("""
                ```json
                {"suggestions":[
                  {"text":"您好，我先帮您核对订单进度，并马上为您催促仓库尽快发出，请您稍等一下这边同步结果给您","toneLabel":"安抚","useWhen":"客户第一次催发货","notFor":"已经确认缺货时"},
                  {"text":"这边理解您着急收货，我先帮您确认当前物流节点，再给您一个明确时间。","toneLabel":"解释","useWhen":"客户想知道时间","notFor":"客户已经表达退款诉求"},
                  {"text":"如果您愿意，我可以先帮您整理问题点，方便人工客服继续跟进。","toneLabel":"承接","useWhen":"需要转人工继续处理","notFor":"客户要求立刻退款"},
                  {"text":"第四条不应保留","toneLabel":"多余","useWhen":"超出上限","notFor":"任何时候"}
                ]}
                ```
                """),
            "agent-1",
            "persona-1",
            "provider-a",
            "model-a"
        ));

        SidebarSuggestionGenerationService.GenerationResult result = service.generate(new SidebarSuggestionGenerationService.GenerationRequest(
            "tenant-a",
            "conv-1",
            "customer-1",
            InboxSidebarClaimState.CLAIMED,
            "agent-1",
            "provider-a",
            "model-a",
            "{\"summary\":\"客户催发货，情绪较急\"}"
        ));

        assertEquals(InboxSidebarSuggestedRepliesState.READY, result.state());
        assertNull(result.failureReason());

        List<Map<String, String>> suggestions = objectMapper.readValue(result.payloadJson(), new TypeReference<>() {});
        assertEquals(3, suggestions.size());
        assertTrue(suggestions.getFirst().get("text").codePointCount(0, suggestions.getFirst().get("text").length()) <= 60);
        assertEquals("安抚", suggestions.getFirst().get("toneLabel"));
        assertEquals("客户第一次催发货", suggestions.getFirst().get("useWhen"));
        assertEquals("已经确认缺货时", suggestions.getFirst().get("notFor"));
        assertFalse(result.payloadJson().contains("第四条不应保留"));

        ArgumentCaptor<AgentExecutionService.AgentExecutionRequest> requestCaptor = ArgumentCaptor.forClass(AgentExecutionService.AgentExecutionRequest.class);
        verify(agentExecutionService).executeStyleOnly(requestCaptor.capture());
        AgentExecutionService.AgentExecutionRequest executionRequest = requestCaptor.getValue();
        assertEquals("agent-1", executionRequest.agentId());
        assertEquals("provider-a", executionRequest.providerCode());
        assertEquals("model-a", executionRequest.modelCode());
        assertEquals(List.of(), executionRequest.messageHistory());

        JsonNode businessContext = objectMapper.readTree(executionRequest.businessContext());
        assertEquals("客户催发货，情绪较急", businessContext.get("insight").get("summary").asText());
        assertEquals("请问订单什么时候发货？我比较着急", businessContext.get("latestEligibleCustomerMessage").asText());
        assertEquals("agent", businessContext.get("latestOutbound").get("role").asText());
        assertEquals("这边先帮您核对订单信息", businessContext.get("latestOutbound").get("text").asText());
        assertEquals("张三", businessContext.get("profile").get("displayName").asText());
        assertTrue(executionRequest.userMessage().contains("最多 3 条"));
    }

    private ChatMessage inboundCustomer(String text) {
        ChatMessage message = new ChatMessage();
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(ChatSenderRole.CUSTOMER);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(text);
        message.setRecalled(false);
        return message;
    }

    private ChatMessage outbound(ChatSenderRole senderRole, String text) {
        ChatMessage message = new ChatMessage();
        message.setDirection(ChatMessageDirection.OUTBOUND);
        message.setSenderRole(senderRole);
        message.setMessageType(ChatMessageType.TEXT);
        message.setTextContent(text);
        message.setRecalled(false);
        return message;
    }
}
