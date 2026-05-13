package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.AiInvokeResponse;
import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentExecutionStyleOnlyTest {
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
        mockAgentAndPersona();
    }

    @Test
    void executeStyleOnlyShouldBypassToolLoadingAndStillInvokeModel() {
        when(aiInvokeService.invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap()))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "provider-a", "[]"));

        AgentExecutionService.AgentExecutionResult result = service.executeStyleOnly(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "conv-1",
            "INBOX_SIDEBAR",
            null,
            null,
            "请生成建议",
            "{\"insight\":\"客户在催单\"}",
            List.of()
        ));

        assertEquals(AgentExecutionService.Status.SUCCESS, result.status());
        assertEquals("[]", result.replies().getFirst());
        verify(grantService, never()).listEnabledByAgent(any());
        verify(toolRegistry, never()).getPromptInstructionsByToolCodes(any());
        verify(toolRegistry, never()).getByToolCodes(any());
        verify(modelResolverService, never()).resolve(any(), any(), any());
        verify(providerAuthService, never()).getPayload(any());
        verify(aiInvokeService).invokeMessages(eq("tenant-a"), eq("provider-a"), eq("deepseek-chat"), anyList(), eq(0.4d), anyMap());
    }

    @Test
    void executeStyleOnlyShouldNotInjectToolRulesEvenWhenUserMessageMentionsInviteCode() {
        when(aiInvokeService.invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap()))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "provider-a", "建议客户先说明使用场景"));

        service.executeStyleOnly(new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "conv-1",
            "INBOX_SIDEBAR",
            null,
            null,
            "客户提到邀请码，给我一条建议",
            "{\"insight\":\"客户在询问注册\"}",
            List.of()
        ));

        ArgumentCaptor<List<ChatMessage>> messagesCaptor = ArgumentCaptor.forClass(List.class);
        verify(aiInvokeService).invokeMessages(eq("tenant-a"), eq("provider-a"), eq("deepseek-chat"), messagesCaptor.capture(), eq(0.4d), anyMap());
        String systemPrompt = ((SystemMessage) messagesCaptor.getValue().getFirst()).text();
        assertTrue(systemPrompt.contains("<PERSONA_PROMPT>"));
        assertTrue(systemPrompt.contains("<REPLY_STYLE_PROMPT>"));
        assertFalse(systemPrompt.contains("<TOOL_RULES>"));
        verify(grantService, never()).listEnabledByAgent(any());
    }

    private void mockAgentAndPersona() {
        AiAgent agent = new AiAgent();
        agent.setId("agent-1");
        agent.setPersonaId("persona-1");
        agent.setReplyStyleId("style-1");
        when(agentService.getById("agent-1")).thenReturn(agent);

        AiPersona persona = new AiPersona();
        persona.setId("persona-1");
        persona.setSystemPrompt("sys");
        persona.setTemperature(BigDecimal.valueOf(0.4));
        persona.setMaxTokens(256);
        persona.setMaxHistoryMessages(8);
        when(personaService.getById("persona-1")).thenReturn(persona);

        AiReplyStyle replyStyle = new AiReplyStyle();
        replyStyle.setId("style-1");
        replyStyle.setStylePrompt("使用稳定、克制的语气");
        when(replyStyleService.getById("style-1")).thenReturn(replyStyle);
    }
}
