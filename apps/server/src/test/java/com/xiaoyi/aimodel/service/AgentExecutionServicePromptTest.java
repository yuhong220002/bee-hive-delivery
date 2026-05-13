package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.tools.ToolRegistry;
import com.xiaoyi.juzi.config.InternalAiProperties;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentExecutionServicePromptTest {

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
    void systemMessageContainsSecurityFramework() throws Exception {
        String systemMessage = buildSystemMessage("sys", List.of("<TOOL name=\"generate_invite_code\">rule</TOOL>"), "ctx");

        assertTrue(systemMessage.contains("<SYSTEM_RULES version=\"1.0\">"));
        assertTrue(systemMessage.contains("<PRIORITY_CHAIN>"));
        assertTrue(systemMessage.contains("<TRUST_BOUNDARY>"));
        assertTrue(systemMessage.contains("<OUTPUT_SAFETY>"));
        assertTrue(systemMessage.contains("</SYSTEM_RULES>"));
    }

    @Test
    void systemMessageContainsPersonaPrompt() throws Exception {
        String systemMessage = buildSystemMessage("可配置角色设定", List.of(), null);

        assertTrue(systemMessage.contains("<PERSONA_PROMPT>"));
        assertTrue(systemMessage.contains("可配置角色设定"));
        assertTrue(systemMessage.contains("</PERSONA_PROMPT>"));
    }

    @Test
    void systemMessageContainsToolRulesWithGlobalPolicy() throws Exception {
        String systemMessage = buildSystemMessage("sys", List.of("<TOOL name=\"generate_invite_code\">rule</TOOL>"), null);

        assertTrue(systemMessage.contains("<TOOL_RULES>"));
        assertTrue(systemMessage.contains("<GLOBAL_TOOL_POLICY>"));
        assertTrue(systemMessage.contains("</TOOL_RULES>"));
    }

    @Test
    void systemMessageContainsReplyStylePromptBetweenPersonaAndToolRules() throws Exception {
        String systemMessage = buildSystemMessage("角色设定", "请使用专业语气回复", List.of("<TOOL name=\"generate_invite_code\">rule</TOOL>"), null);

        assertTrue(systemMessage.contains("<REPLY_STYLE_PROMPT>"));
        assertTrue(systemMessage.contains("请使用专业语气回复"));
        assertTrue(systemMessage.indexOf("<PERSONA_PROMPT>") < systemMessage.indexOf("<REPLY_STYLE_PROMPT>"));
        assertTrue(systemMessage.indexOf("<REPLY_STYLE_PROMPT>") < systemMessage.indexOf("<TOOL_RULES>"));
    }

    @Test
    void systemMessageEscapesBusinessContext() throws Exception {
        String systemMessage = buildSystemMessage("sys", List.of(), "<script>alert(1)</script>");

        assertFalse(systemMessage.contains("<script>alert(1)</script>"));
        assertTrue(systemMessage.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(systemMessage.indexOf("</SYSTEM_RULES>") < systemMessage.indexOf("<BUSINESS_CONTEXT>"));
    }

    @Test
    void systemMessageNoToolRulesWhenNoToolsGranted() throws Exception {
        String systemMessage = buildSystemMessage("sys", List.of(), "ctx");

        assertFalse(systemMessage.contains("<TOOL_RULES>"));
    }

    @Test
    void escapeXmlHandlesSpecialChars() throws Exception {
        Method escapeXml = AgentExecutionService.class.getDeclaredMethod("escapeXml", String.class);
        escapeXml.setAccessible(true);

        String escaped = (String) escapeXml.invoke(null, "Tom & Jerry <tag>");

        assertEquals("Tom &amp; Jerry &lt;tag&gt;", escaped);
    }

    @Test
    void promptSnapshotContainsConversationHistoryAndCurrentUserMessage() throws Exception {
        Method renderPromptSnapshot = AgentExecutionService.class.getDeclaredMethod(
            "renderPromptSnapshot",
            String.class,
            List.class,
            String.class
        );
        renderPromptSnapshot.setAccessible(true);

        List<ChatMessage> historyMessages = List.of(
            AiMessage.from("之前给过邀请码 ABC123"),
            UserMessage.from("给我个注册码")
        );

        String snapshot = (String) renderPromptSnapshot.invoke(service, "<SYSTEM_RULES version=\"1.0\">rule</SYSTEM_RULES>", historyMessages, "我要注册");

        assertTrue(snapshot.startsWith("<SYSTEM_RULES version=\"1.0\">rule</SYSTEM_RULES>"));
        assertTrue(snapshot.contains("<CONVERSATION_HISTORY>"));
        assertTrue(snapshot.contains("<MESSAGE role=\"assistant\">之前给过邀请码 ABC123</MESSAGE>"));
        assertTrue(snapshot.contains("<MESSAGE role=\"user\">给我个注册码</MESSAGE>"));
        assertTrue(snapshot.contains("<CURRENT_USER_MESSAGE>\n我要注册\n</CURRENT_USER_MESSAGE>"));
        assertTrue(snapshot.contains("我要注册"));
    }

    @Test
    void promptSnapshotMarksEmptyConversationHistory() throws Exception {
        Method renderPromptSnapshot = AgentExecutionService.class.getDeclaredMethod(
            "renderPromptSnapshot",
            String.class,
            List.class,
            String.class
        );
        renderPromptSnapshot.setAccessible(true);

        String snapshot = (String) renderPromptSnapshot.invoke(service, "system", List.of(), "你好");

        assertTrue(snapshot.contains("<CONVERSATION_HISTORY>\n<empty>\n</CONVERSATION_HISTORY>"));
        assertTrue(snapshot.contains("<CURRENT_USER_MESSAGE>\n你好\n</CURRENT_USER_MESSAGE>"));
    }

    @Test
    void promptSnapshotEscapesHistoryAndCurrentUserMessage() throws Exception {
        Method renderPromptSnapshot = AgentExecutionService.class.getDeclaredMethod(
            "renderPromptSnapshot",
            String.class,
            List.class,
            String.class
        );
        renderPromptSnapshot.setAccessible(true);

        List<ChatMessage> historyMessages = List.of(
            UserMessage.from("<tag>&value</tag>")
        );

        String snapshot = (String) renderPromptSnapshot.invoke(service, "system", historyMessages, "</CURRENT_USER_MESSAGE>&");

        assertTrue(snapshot.contains("<MESSAGE role=\"user\">&lt;tag&gt;&amp;value&lt;/tag&gt;</MESSAGE>"));
        assertTrue(snapshot.contains("<CURRENT_USER_MESSAGE>\n&lt;/CURRENT_USER_MESSAGE&gt;&amp;\n</CURRENT_USER_MESSAGE>"));
        assertFalse(snapshot.contains("<MESSAGE role=\"user\"><tag>&value</tag></MESSAGE>"));
    }

    private String buildSystemMessage(String systemPrompt, List<String> toolInstructions, String businessContext) throws Exception {
        return buildSystemMessage(systemPrompt, null, toolInstructions, businessContext);
    }

    private String buildSystemMessage(String systemPrompt, String replyStylePrompt, List<String> toolInstructions, String businessContext) throws Exception {
        Method buildSystemMessage = AgentExecutionService.class.getDeclaredMethod(
            "buildSystemMessage",
            AgentExecutionService.AgentExecutionRequest.class,
            Class.forName("com.xiaoyi.aimodel.service.AgentExecutionService$PersonaConfig"),
            String.class,
            List.class
        );
        buildSystemMessage.setAccessible(true);

        Class<?> personaConfigClass = Class.forName("com.xiaoyi.aimodel.service.AgentExecutionService$PersonaConfig");
        var constructor = personaConfigClass.getDeclaredConstructor(String.class, String.class, Double.class, Integer.class, int.class);
        constructor.setAccessible(true);
        Object personaConfig = constructor.newInstance("persona-1", systemPrompt, 0.5d, 512, 10);

        AgentExecutionService.AgentExecutionRequest request = new AgentExecutionService.AgentExecutionRequest(
            "tenant-a",
            "agent-1",
            "provider-a",
            "deepseek-chat",
            "chat-1",
            "JUZI",
            "binding-1",
            "user-1",
            "你好",
            businessContext,
            List.of()
        );
        return (String) buildSystemMessage.invoke(service, request, personaConfig, replyStylePrompt, toolInstructions);
    }
}
