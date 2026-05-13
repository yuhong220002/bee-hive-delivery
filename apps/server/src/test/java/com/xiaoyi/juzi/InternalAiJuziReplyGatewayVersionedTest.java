package com.xiaoyi.juzi;

import com.xiaoyi.aimodel.service.AgentExecutionService;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.config.InternalAiProperties;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.AIMessageStorageService;
import com.xiaoyi.juzi.service.InternalAiJuziReplyGateway;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import com.xiaoyi.juzi.service.JuziMessageService;
import com.xiaoyi.juzi.service.RequestStatusService;
import com.xiaoyi.juzi.spi.JuziReplyGateway;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InternalAiJuziReplyGatewayVersionedTest {

    @Test
    void usesResolvedUserIdAsInviteSourceUserId() {
        JuziWecomAccountBindingRepository juziWecomAccountBindingRepository = Mockito.mock(JuziWecomAccountBindingRepository.class);
        JuziAgentBindingService agentBindingService = Mockito.mock(JuziAgentBindingService.class);
        RequestStatusService requestStatusService = Mockito.mock(RequestStatusService.class);
        AgentExecutionService agentExecutionService = Mockito.mock(AgentExecutionService.class);
        ChatMessageService chatMessageService = Mockito.mock(ChatMessageService.class);
        AIMessageStorageService aiMessageStorageService = Mockito.mock(AIMessageStorageService.class);
        JuziMessageService juziMessageService = Mockito.mock(JuziMessageService.class);
        TenantContextAccessor tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        InternalAiProperties properties = new InternalAiProperties();
        properties.setFallbackErrorMessage("fallback");

        when(tenantContextAccessor.withTenantId(eq("tenant-a"), any(java.util.function.Supplier.class)))
            .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        JuziWecomAccountBinding wecomAccountBinding = new JuziWecomAccountBinding();
        wecomAccountBinding.setId("tb-1");
        wecomAccountBinding.setTokenValue("token-1");
        wecomAccountBinding.setImBotId("bot-1");
        wecomAccountBinding.setWecomUserId("hanyiliu");
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId("tenant-a", "bot-1")).thenReturn(Optional.of(wecomAccountBinding));

        JuziAgentBinding binding = new JuziAgentBinding();
        binding.setBindingId("tb-1");
        binding.setAgentId("agent-1");
        binding.setProviderCode("zhipuai-coding-plan");
        binding.setModelCode("glm-4.7");
        when(agentBindingService.findEnabledByBindingId("tb-1")).thenReturn(Optional.of(binding));

        when(chatMessageService.getRecentPromptHistory("chat-1", 20, "msg-1")).thenReturn(Collections.emptyList());
        when(agentExecutionService.execute(any())).thenReturn(
            AgentExecutionService.AgentExecutionResult.success(List.of("hello"), "agent-1", "persona-1", "zhipuai-coding-plan", "deepseek-chat")
        );
        when(requestStatusService.isValid("chat-1", "tenant-a", "req-1")).thenReturn(true);
        when(juziMessageService.sendMessageByWecom("hanyiliu", "external-user-1", "hello", "token-1")).thenReturn("ok");
        ChatMessage outboundMessage = newOutboundChatMessage("outbound-1");
        when(chatMessageService.storeOutboundAiMessage(any())).thenReturn(outboundMessage);

        InternalAiJuziReplyGateway gateway = new InternalAiJuziReplyGateway(
            properties,
            juziWecomAccountBindingRepository,
            agentBindingService,
            requestStatusService,
            agentExecutionService,
            chatMessageService,
            aiMessageStorageService,
            juziMessageService,
            tenantContextAccessor,
            meterRegistry
        );

        JuziReplyGateway.ReplyResult result = gateway.generateReply(new JuziReplyGateway.ReplyRequest(
            "tenant-a",
            "chat-1",
            "req-1",
            "msg-1",
            "user-1",
            "external-user-1",
            "bot-1",
            "contact-1",
            null,
            "token-1",
            "你好",
            null,
            false,
            null,
            null,
            null
        ));

        assertEquals(JuziReplyGateway.Status.SUCCESS, result.status());
        assertEquals(1, result.replies().size());
        assertEquals(outboundMessage, result.chatMessage());

        ArgumentCaptor<AgentExecutionService.AgentExecutionRequest> requestCaptor =
            ArgumentCaptor.forClass(AgentExecutionService.AgentExecutionRequest.class);
        verify(agentExecutionService).execute(requestCaptor.capture());
        AgentExecutionService.AgentExecutionRequest request = requestCaptor.getValue();
        assertEquals("tenant-a", request.tenantId());
        assertEquals("JUZI", request.sourceType());
        assertEquals("bot-1", request.sourceConfigId());
        assertEquals("user-1", request.sourceUserId());
        var inOrder = inOrder(aiMessageStorageService, requestStatusService, juziMessageService, chatMessageService);
        inOrder.verify(aiMessageStorageService).storeAssistantMessage(any(), any(), any(), any(), any(), any(), any());
        inOrder.verify(requestStatusService).isValid("chat-1", "tenant-a", "req-1");
        inOrder.verify(juziMessageService).sendMessageByWecom("hanyiliu", "external-user-1", "hello", "token-1");
        inOrder.verify(requestStatusService).complete("chat-1", "tenant-a", "req-1");
        inOrder.verify(chatMessageService).storeOutboundAiMessage(any());
        verify(juziMessageService).sendMessageByWecom("hanyiliu", "external-user-1", "hello", "token-1");
        verify(requestStatusService).complete("chat-1", "tenant-a", "req-1");
    }

    @Test
    void staleRequestSkipsOutboundSendAndCompletion() {
        JuziWecomAccountBindingRepository juziWecomAccountBindingRepository = Mockito.mock(JuziWecomAccountBindingRepository.class);
        JuziAgentBindingService agentBindingService = Mockito.mock(JuziAgentBindingService.class);
        RequestStatusService requestStatusService = Mockito.mock(RequestStatusService.class);
        AgentExecutionService agentExecutionService = Mockito.mock(AgentExecutionService.class);
        ChatMessageService chatMessageService = Mockito.mock(ChatMessageService.class);
        AIMessageStorageService aiMessageStorageService = Mockito.mock(AIMessageStorageService.class);
        JuziMessageService juziMessageService = Mockito.mock(JuziMessageService.class);
        TenantContextAccessor tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        InternalAiProperties properties = new InternalAiProperties();
        properties.setFallbackErrorMessage("fallback");

        when(tenantContextAccessor.withTenantId(eq("tenant-a"), any(java.util.function.Supplier.class)))
            .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        JuziWecomAccountBinding wecomAccountBinding = new JuziWecomAccountBinding();
        wecomAccountBinding.setId("tb-1");
        wecomAccountBinding.setTokenValue("token-1");
        wecomAccountBinding.setImBotId("bot-1");
        wecomAccountBinding.setWecomUserId("hanyiliu");
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId("tenant-a", "bot-1")).thenReturn(Optional.of(wecomAccountBinding));

        JuziAgentBinding binding = new JuziAgentBinding();
        binding.setBindingId("tb-1");
        binding.setAgentId("agent-1");
        binding.setProviderCode("zhipuai-coding-plan");
        binding.setModelCode("glm-4.7");
        when(agentBindingService.findEnabledByBindingId("tb-1")).thenReturn(Optional.of(binding));

        when(chatMessageService.getRecentPromptHistory("chat-1", 20, "msg-1")).thenReturn(Collections.emptyList());
        when(agentExecutionService.execute(any())).thenReturn(
            AgentExecutionService.AgentExecutionResult.success(List.of("hello"), "agent-1", "persona-1", "zhipuai-coding-plan", "deepseek-chat")
        );
        when(requestStatusService.isValid("chat-1", "tenant-a", "req-1")).thenReturn(false);

        InternalAiJuziReplyGateway gateway = new InternalAiJuziReplyGateway(
            properties,
            juziWecomAccountBindingRepository,
            agentBindingService,
            requestStatusService,
            agentExecutionService,
            chatMessageService,
            aiMessageStorageService,
            juziMessageService,
            tenantContextAccessor,
            meterRegistry
        );

        JuziReplyGateway.ReplyResult result = gateway.generateReply(new JuziReplyGateway.ReplyRequest(
            "tenant-a",
            "chat-1",
            "req-1",
            "msg-1",
            "user-1",
            "external-user-1",
            "bot-1",
            "contact-1",
            null,
            "token-1",
            "你好",
            null,
            false,
            null,
            null,
            null
        ));

        assertEquals(JuziReplyGateway.Status.ACCEPTED, result.status());
        assertNull(result.chatMessage());
        verify(juziMessageService, never()).sendMessageByWecom(any(), any(), any(), any());
        verify(requestStatusService, never()).complete(any(), any(), any());
    }

    @Test
    void sendFailureDoesNotCompleteRequestStatus() {
        JuziWecomAccountBindingRepository juziWecomAccountBindingRepository = Mockito.mock(JuziWecomAccountBindingRepository.class);
        JuziAgentBindingService agentBindingService = Mockito.mock(JuziAgentBindingService.class);
        RequestStatusService requestStatusService = Mockito.mock(RequestStatusService.class);
        AgentExecutionService agentExecutionService = Mockito.mock(AgentExecutionService.class);
        ChatMessageService chatMessageService = Mockito.mock(ChatMessageService.class);
        AIMessageStorageService aiMessageStorageService = Mockito.mock(AIMessageStorageService.class);
        JuziMessageService juziMessageService = Mockito.mock(JuziMessageService.class);
        TenantContextAccessor tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        InternalAiProperties properties = new InternalAiProperties();
        properties.setFallbackErrorMessage("fallback");

        when(tenantContextAccessor.withTenantId(eq("tenant-a"), any(java.util.function.Supplier.class)))
            .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        JuziWecomAccountBinding wecomAccountBinding = new JuziWecomAccountBinding();
        wecomAccountBinding.setId("tb-1");
        wecomAccountBinding.setTokenValue("token-1");
        wecomAccountBinding.setImBotId("bot-1");
        wecomAccountBinding.setWecomUserId("hanyiliu");
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId("tenant-a", "bot-1")).thenReturn(Optional.of(wecomAccountBinding));

        JuziAgentBinding binding = new JuziAgentBinding();
        binding.setBindingId("tb-1");
        binding.setAgentId("agent-1");
        binding.setProviderCode("zhipuai-coding-plan");
        binding.setModelCode("glm-4.7");
        when(agentBindingService.findEnabledByBindingId("tb-1")).thenReturn(Optional.of(binding));

        when(chatMessageService.getRecentPromptHistory("chat-1", 20, "msg-1")).thenReturn(Collections.emptyList());
        when(agentExecutionService.execute(any())).thenReturn(
            AgentExecutionService.AgentExecutionResult.success(List.of("hello"), "agent-1", "persona-1", "zhipuai-coding-plan", "deepseek-chat")
        );
        when(requestStatusService.isValid("chat-1", "tenant-a", "req-1")).thenReturn(true);
        doThrow(new RuntimeException("send failed")).when(juziMessageService)
            .sendMessageByWecom("hanyiliu", "external-user-1", "hello", "token-1");

        InternalAiJuziReplyGateway gateway = new InternalAiJuziReplyGateway(
            properties,
            juziWecomAccountBindingRepository,
            agentBindingService,
            requestStatusService,
            agentExecutionService,
            chatMessageService,
            aiMessageStorageService,
            juziMessageService,
            tenantContextAccessor,
            meterRegistry
        );

        JuziReplyGateway.ReplyResult result = gateway.generateReply(new JuziReplyGateway.ReplyRequest(
            "tenant-a",
            "chat-1",
            "req-1",
            "msg-1",
            "user-1",
            "external-user-1",
            "bot-1",
            "contact-1",
            null,
            "token-1",
            "你好",
            null,
            false,
            null,
            null,
            null
        ));

        assertEquals(JuziReplyGateway.Status.FAILURE, result.status());
        assertNull(result.chatMessage());
        verify(requestStatusService, never()).complete(any(), any(), any());
        verify(chatMessageService, never()).storeOutboundAiMessage(any());
    }

    @Test
    void failsWhenNoBindingExists() {
        JuziWecomAccountBindingRepository juziWecomAccountBindingRepository = Mockito.mock(JuziWecomAccountBindingRepository.class);
        JuziAgentBindingService agentBindingService = Mockito.mock(JuziAgentBindingService.class);
        RequestStatusService requestStatusService = Mockito.mock(RequestStatusService.class);
        AgentExecutionService agentExecutionService = Mockito.mock(AgentExecutionService.class);
        ChatMessageService chatMessageService = Mockito.mock(ChatMessageService.class);
        AIMessageStorageService aiMessageStorageService = Mockito.mock(AIMessageStorageService.class);
        JuziMessageService juziMessageService = Mockito.mock(JuziMessageService.class);
        TenantContextAccessor tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        InternalAiProperties properties = new InternalAiProperties();
        properties.setFallbackErrorMessage("fallback");

        when(tenantContextAccessor.withTenantId(eq("tenant-a"), any(java.util.function.Supplier.class)))
            .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId("tenant-a", "bot-1")).thenReturn(Optional.empty());

        InternalAiJuziReplyGateway gateway = new InternalAiJuziReplyGateway(
            properties,
            juziWecomAccountBindingRepository,
            agentBindingService,
            requestStatusService,
            agentExecutionService,
            chatMessageService,
            aiMessageStorageService,
            juziMessageService,
            tenantContextAccessor,
            meterRegistry
        );

        JuziReplyGateway.ReplyResult result = gateway.generateReply(new JuziReplyGateway.ReplyRequest(
            "tenant-a",
            "chat-1",
            "req-1",
            "msg-1",
            "user-1",
            "external-user-1",
            "bot-1",
            "contact-1",
            null,
            "token-1",
            "你好",
            null,
            false,
            null,
            null,
            null
        ));

        assertEquals(JuziReplyGateway.Status.FAILURE, result.status());
        assertNull(result.chatMessage());
        Counter counter = meterRegistry.find("juzi_agent_binding_missing_total").counter();
        assertNotNull(counter);
        assertEquals(1.0, counter.count());
    }

    @Test
    void groupChatShouldReturnUnsupportedWithoutExecutingAgent() {
        JuziWecomAccountBindingRepository juziWecomAccountBindingRepository = Mockito.mock(JuziWecomAccountBindingRepository.class);
        JuziAgentBindingService agentBindingService = Mockito.mock(JuziAgentBindingService.class);
        RequestStatusService requestStatusService = Mockito.mock(RequestStatusService.class);
        AgentExecutionService agentExecutionService = Mockito.mock(AgentExecutionService.class);
        ChatMessageService chatMessageService = Mockito.mock(ChatMessageService.class);
        AIMessageStorageService aiMessageStorageService = Mockito.mock(AIMessageStorageService.class);
        JuziMessageService juziMessageService = Mockito.mock(JuziMessageService.class);
        TenantContextAccessor tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        InternalAiProperties properties = new InternalAiProperties();
        properties.setFallbackErrorMessage("fallback");

        InternalAiJuziReplyGateway gateway = new InternalAiJuziReplyGateway(
            properties,
            juziWecomAccountBindingRepository,
            agentBindingService,
            requestStatusService,
            agentExecutionService,
            chatMessageService,
            aiMessageStorageService,
            juziMessageService,
            tenantContextAccessor,
            meterRegistry
        );

        JuziReplyGateway.ReplyResult result = gateway.generateReply(new JuziReplyGateway.ReplyRequest(
            "tenant-a",
            "room-1",
            "req-1",
            "msg-1",
            "user-1",
            null,
            "bot-1",
            null,
            "room-1",
            "token-1",
            "你好",
            null,
            true,
            null,
            null,
            null
        ));

        assertEquals(JuziReplyGateway.Status.UNSUPPORTED, result.status());
        assertEquals("群聊暂不支持自动回复", result.message());
        assertNull(result.chatMessage());
        verify(agentExecutionService, never()).execute(any());
        verify(juziMessageService, never()).sendGroupMessage(any(), any(), any());
    }

    private ChatMessage newOutboundChatMessage(String id) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setId(id);
        return chatMessage;
    }
}
