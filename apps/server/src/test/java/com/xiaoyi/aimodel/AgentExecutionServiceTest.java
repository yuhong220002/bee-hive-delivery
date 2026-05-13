package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.AiInvokeResponse;
import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.entity.AiAgentToolGrant;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.exception.AiReplyStyleNotFoundException;
import com.xiaoyi.aimodel.service.AgentExecutionService;
import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.aimodel.service.AiAgentToolGrantService;
import com.xiaoyi.aimodel.service.AiInvokeService;
import com.xiaoyi.aimodel.service.AiModelResolverService;
import com.xiaoyi.aimodel.service.AiPersonaService;
import com.xiaoyi.aimodel.service.AiProviderAuthService;
import com.xiaoyi.aimodel.service.AiReplyStyleService;
import com.xiaoyi.aimodel.tools.ToolRegistry;
import com.xiaoyi.juzi.config.InternalAiProperties;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentExecutionServiceTest {
    @Mock
    private AiAgentService agentService;
    @Mock
    private AiPersonaService personaService;
    @Mock
    private AiReplyStyleService replyStyleService;
    @Mock
    private AiAgentToolGrantService grantService;
    @Mock
    private AiInvokeService aiInvokeService;
    @Mock
    private AiModelResolverService modelResolverService;
    @Mock
    private AiProviderAuthService providerAuthService;
    @Mock
    private ToolRegistry toolRegistry;

    private AgentExecutionService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        InternalAiProperties properties = new InternalAiProperties();
        properties.setDefaultSystemPrompt("default");
        properties.setDefaultTemperature(0.7);
        properties.setDefaultMaxTokens(1024);
        properties.setDefaultMaxHistoryMessages(20);
        properties.setFallbackErrorMessage("fallback");
        service = new AgentExecutionService(
            agentService,
            personaService,
            replyStyleService,
            grantService,
            aiInvokeService,
            modelResolverService,
            providerAuthService,
            toolRegistry,
            properties
        );
    }

    @Test
    void executeReturnsReplyWithStructuredMessages() {
        mockAgentAndPersona();
        when(grantService.listEnabledByAgent("agent-1")).thenReturn(List.of());
        when(aiInvokeService.invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap()))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "openai", "hello"));

        AgentExecutionService.AgentExecutionResult result = service.execute(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "你好",
            "customer_status: unknown",
            List.of(
                Map.of("role", "assistant", "content", "你好，这里是小易。"),
                Map.of("role", "user", "content", "你们是做什么的")
            )
        ));

        assertEquals(AgentExecutionService.Status.SUCCESS, result.status());
        assertEquals("hello", result.replies().getFirst());

        ArgumentCaptor<List<ChatMessage>> messagesCaptor = ArgumentCaptor.forClass(List.class);
        verify(aiInvokeService).invokeMessages(eq("tenant-a"), eq("provider-a"), eq("deepseek-chat"), messagesCaptor.capture(), eq(0.5d), anyMap());
        List<ChatMessage> messages = messagesCaptor.getValue();
        assertEquals(4, messages.size());
        assertTrue(messages.getFirst() instanceof SystemMessage);
        assertTrue(((SystemMessage) messages.getFirst()).text().contains("<SYSTEM_RULES version=\"1.0\">"));
        assertTrue(((SystemMessage) messages.getFirst()).text().contains("<PERSONA_PROMPT>"));
        assertTrue(((SystemMessage) messages.getFirst()).text().contains("<REPLY_STYLE_PROMPT>"));
        assertTrue(((SystemMessage) messages.getFirst()).text().contains("<BUSINESS_CONTEXT>"));
        assertTrue(((SystemMessage) messages.getFirst()).text().contains("customer_status: unknown"));
        assertTrue(messages.get(1).toString().contains("你好，这里是小易。"));
        assertTrue(messages.get(2).toString().contains("你们是做什么的"));
        assertTrue(messages.getLast() instanceof UserMessage);
    }

    @Test
    void executeReturnsSafeFailureWhenInviteToolMissing() {
        mockAgentAndPersona();
        when(grantService.listEnabledByAgent("agent-1")).thenReturn(List.of());

        AgentExecutionService.AgentExecutionResult result = service.execute(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "哈喽，注册码给我一个",
            null,
            Collections.emptyList()
        ));

        assertEquals("当前无法安全生成邀请码，请稍后再试。", result.replies().getFirst());
        verify(aiInvokeService, never()).invokeMessages(any(), any(), any(), anyList(), any(), any());
    }

    @Test
    void executeReturnsSafeFailureWhenToolCallNotSupportedForInviteIntent() {
        mockAgentAndPersona();

        AiAgentToolGrant grant = new AiAgentToolGrant();
        grant.setToolCode("generate_invite_code");
        when(grantService.listEnabledByAgent("agent-1")).thenReturn(List.of(grant));

        AiModel model = new AiModel();
        model.setToolCall(false);
        model.setModelCode("deepseek-chat");
        AiProvider provider = new AiProvider();
        provider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        AiProviderAuth auth = new AiProviderAuth();
        when(modelResolverService.resolve("tenant-a", "provider-a", "deepseek-chat"))
            .thenReturn(new AiModelResolverService.ResolvedModel(model, provider, auth));
        when(toolRegistry.getPromptInstructionsByToolCodes(List.of("generate_invite_code")))
            .thenReturn(List.of("<TOOL name=\"generate_invite_code\">\n<EXECUTION>必须通过工具获取当前结果。</EXECUTION>\n</TOOL>"));

        AgentExecutionService.AgentExecutionResult result = service.execute(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "重新生成一个注册码",
            null,
            Collections.emptyList()
        ));

        assertEquals("当前无法安全生成邀请码，请稍后再试。", result.replies().getFirst());
        verify(toolRegistry, never()).getByToolCodes(any());
        verify(aiInvokeService, never()).invokeMessages(any(), any(), any(), anyList(), any(), any());
    }

    @Test
    void executeThrowsForBlankAgentId() {
        assertThrows(IllegalArgumentException.class, () -> service.execute(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            " ",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "hi",
            null,
            List.of(Map.of("role", "user", "content", "a"))
        )));
    }

    @Test
    void executeThrowsForBlankModelCode() {
        assertThrows(IllegalArgumentException.class, () -> service.execute(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            " ",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "hi",
            null,
            List.of(Map.of("role", "user", "content", "a"))
        )));
    }

    @Test
    void executeFallsBackWhenReplyStyleMissing() {
        mockAgentAndPersona();
        when(replyStyleService.getById("style-1")).thenThrow(new AiReplyStyleNotFoundException("Reply style not found: style-1"));
        when(grantService.listEnabledByAgent("agent-1")).thenReturn(List.of());
        when(aiInvokeService.invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap()))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "openai", "hello"));

        AgentExecutionService.AgentExecutionResult result = service.execute(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "你好",
            null,
            List.of()
        ));

        assertEquals(AgentExecutionService.Status.SUCCESS, result.status());
        ArgumentCaptor<List<ChatMessage>> messagesCaptor = ArgumentCaptor.forClass(List.class);
        verify(aiInvokeService).invokeMessages(eq("tenant-a"), eq("provider-a"), eq("deepseek-chat"), messagesCaptor.capture(), eq(0.5d), anyMap());
        assertTrue(((SystemMessage) messagesCaptor.getValue().getFirst()).text().contains("<PERSONA_PROMPT>"));
        assertTrue(((SystemMessage) messagesCaptor.getValue().getFirst()).text().contains("sys"));
        assertTrue(!((SystemMessage) messagesCaptor.getValue().getFirst()).text().contains("<REPLY_STYLE_PROMPT>"));
    }

    @Test
    void executeStillInjectsPromptForAlreadyBoundDisabledReplyStyle() {
        mockAgentAndPersona(AiConfigStatus.DISABLED);
        when(grantService.listEnabledByAgent("agent-1")).thenReturn(List.of());
        when(aiInvokeService.invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap()))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "openai", "hello"));

        AgentExecutionService.AgentExecutionResult result = service.execute(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "你好",
            null,
            List.of()
        ));

        assertEquals(AgentExecutionService.Status.SUCCESS, result.status());
        ArgumentCaptor<List<ChatMessage>> messagesCaptor = ArgumentCaptor.forClass(List.class);
        verify(aiInvokeService).invokeMessages(eq("tenant-a"), eq("provider-a"), eq("deepseek-chat"), messagesCaptor.capture(), eq(0.5d), anyMap());
        assertTrue(((SystemMessage) messagesCaptor.getValue().getFirst()).text().contains("<REPLY_STYLE_PROMPT>"));
        assertTrue(((SystemMessage) messagesCaptor.getValue().getFirst()).text().contains("请使用专业语气回复"));
    }

    @Test
    void executeDoesNotSwallowNonNotFoundReplyStyleFailures() {
        mockAgentAndPersona();
        when(replyStyleService.getById("style-1")).thenThrow(new IllegalStateException("database unavailable"));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> service.execute(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "你好",
            null,
            List.of()
        )));

        assertEquals("database unavailable", ex.getMessage());
        verify(aiInvokeService, never()).invokeMessages(any(), any(), any(), anyList(), any(), any());
    }

    private void mockAgentAndPersona() {
        mockAgentAndPersona(AiConfigStatus.ENABLED);
    }

    private void mockAgentAndPersona(AiConfigStatus replyStyleStatus) {
        AiAgent agent = new AiAgent();
        agent.setId("agent-1");
        agent.setPersonaId("persona-1");
        agent.setReplyStyleId("style-1");
        when(agentService.getById("agent-1")).thenReturn(agent);

        AiPersona persona = new AiPersona();
        persona.setId("persona-1");
        persona.setSystemPrompt("sys");
        persona.setTemperature(BigDecimal.valueOf(0.5));
        persona.setMaxTokens(512);
        persona.setMaxHistoryMessages(10);
        when(personaService.getById("persona-1")).thenReturn(persona);

        AiReplyStyle replyStyle = new AiReplyStyle();
        replyStyle.setId("style-1");
        replyStyle.setStatus(replyStyleStatus);
        replyStyle.setStylePrompt("请使用专业语气回复");
        when(replyStyleService.getById("style-1")).thenReturn(replyStyle);
    }
}
