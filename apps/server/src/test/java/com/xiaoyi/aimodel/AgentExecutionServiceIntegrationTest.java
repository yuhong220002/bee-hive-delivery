package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.AiInvokeResponse;
import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.entity.AiAgentToolGrant;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiProviderType;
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
import dev.langchain4j.model.chat.ChatModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentExecutionServiceIntegrationTest {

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

    private StubAgentExecutionService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        InternalAiProperties properties = new InternalAiProperties();
        properties.setDefaultSystemPrompt("default");
        properties.setDefaultTemperature(0.7);
        properties.setDefaultMaxTokens(1024);
        properties.setDefaultMaxHistoryMessages(20);
        properties.setFallbackErrorMessage("fallback");

        service = new StubAgentExecutionService(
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

        AiAgent agent = new AiAgent();
        agent.setId("agent-1");
        agent.setPersonaId("persona-1");
        when(agentService.getById("agent-1")).thenReturn(agent);

        AiPersona persona = new AiPersona();
        persona.setId("persona-1");
        when(personaService.getById("persona-1")).thenReturn(persona);
    }

    @Test
    void shouldCallToolPathWhenGrantedAndSupported() {
        AiAgentToolGrant grant = new AiAgentToolGrant();
        grant.setToolCode("generate_invite_code");
        when(grantService.listEnabledByAgent("agent-1")).thenReturn(List.of(grant));
        when(toolRegistry.getByToolCodes(List.of("generate_invite_code"))).thenReturn(List.of(new Object()));

        AiModel model = new AiModel();
        model.setModelCode("deepseek-chat");
        model.setToolCall(true);
        AiProvider provider = new AiProvider();
        provider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        AiProviderAuth auth = new AiProviderAuth();
        when(modelResolverService.resolve("tenant-a", "provider-a", "deepseek-chat"))
            .thenReturn(new AiModelResolverService.ResolvedModel(model, provider, auth));
        when(providerAuthService.getPayload(auth)).thenReturn("key");

        AgentExecutionService.AgentExecutionResult result = service.execute(buildRequest());

        assertEquals("tool-reply", result.replies().getFirst());
        assertTrue(service.toolConversationCalled);
        assertEquals(0, service.historyMessages.size());
        verify(aiInvokeService, never()).invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap());
    }

    @Test
    void shouldFallbackWhenNoToolGrantAndNoInviteIntent() {
        when(grantService.listEnabledByAgent("agent-1")).thenReturn(List.of());
        when(aiInvokeService.invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap()))
            .thenReturn(new AiInvokeResponse("deepseek-chat", "openai", "plain-reply"));

        AgentExecutionService.AgentExecutionResult result = service.execute(nonInviteRequest());

        assertEquals("plain-reply", result.replies().getFirst());
        assertFalse(service.toolConversationCalled);
    }

    @Test
    void shouldReturnSafeFailureWhenToolExecutionThrowsForInviteIntent() {
        AiAgentToolGrant grant = new AiAgentToolGrant();
        grant.setToolCode("generate_invite_code");
        when(grantService.listEnabledByAgent("agent-1")).thenReturn(List.of(grant));
        when(toolRegistry.getByToolCodes(List.of("generate_invite_code"))).thenReturn(List.of(new Object()));

        AiModel model = new AiModel();
        model.setModelCode("deepseek-chat");
        model.setToolCall(true);
        AiProvider provider = new AiProvider();
        provider.setProviderType(AiProviderType.OPENAI_COMPATIBLE);
        AiProviderAuth auth = new AiProviderAuth();
        when(modelResolverService.resolve("tenant-a", "provider-a", "deepseek-chat"))
            .thenReturn(new AiModelResolverService.ResolvedModel(model, provider, auth));
        when(providerAuthService.getPayload(auth)).thenReturn("key");

        service.throwOnToolConversation = true;
        AgentExecutionService.AgentExecutionResult result = service.execute(buildRequest());

        assertEquals("当前无法安全生成邀请码，请稍后再试。", result.replies().getFirst());
        assertTrue(service.toolConversationCalled);
        verify(aiInvokeService, never()).invokeMessages(any(), any(), any(), anyList(), anyDouble(), anyMap());
    }

    private AgentExecutionService.AgentExecutionRequest buildRequest() {
        return new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "我要注册",
            null,
            Collections.emptyList()
        );
    }

    private AgentExecutionService.AgentExecutionRequest nonInviteRequest() {
        return new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "token-binding-1",
            "ext-user-1",
            "你们这是个什么系统",
            null,
            Collections.emptyList()
        );
    }

    private static final class StubAgentExecutionService extends AgentExecutionService {
        private boolean toolConversationCalled;
        private boolean throwOnToolConversation;
        private String capturedSystemMessage;
        private List<ChatMessage> historyMessages = List.of();

        private StubAgentExecutionService(
            AiAgentService agentService,
            AiPersonaService personaService,
            AiReplyStyleService replyStyleService,
            AiAgentToolGrantService agentToolGrantService,
            AiInvokeService aiInvokeService,
            AiModelResolverService modelResolverService,
            AiProviderAuthService providerAuthService,
            ToolRegistry toolRegistry,
            InternalAiProperties properties
        ) {
            super(agentService, personaService, replyStyleService, agentToolGrantService, aiInvokeService, modelResolverService, providerAuthService, toolRegistry, properties);
        }

        @Override
        protected ChatModel buildChatModel(com.xiaoyi.aimodel.entity.AiModel model, AiProvider provider, String apiKey, Double personaTemperature, Integer personaMaxTokens) {
            return mock(ChatModel.class);
        }

        @Override
        protected String executeToolConversation(
            ChatModel chatModel,
            List<Object> tools,
            String systemMessage,
            List<ChatMessage> historyMessages,
            String userMessage,
            int maxHistoryMessages
        ) {
            this.toolConversationCalled = true;
            this.capturedSystemMessage = systemMessage;
            this.historyMessages = historyMessages;
            if (throwOnToolConversation) {
                throw new RuntimeException("tool failed");
            }
            return "tool-reply";
        }
    }
}
