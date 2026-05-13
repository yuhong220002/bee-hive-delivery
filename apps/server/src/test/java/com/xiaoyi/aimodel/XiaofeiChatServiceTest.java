package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.XiaofeiChatRequest;
import com.xiaoyi.aimodel.dto.XiaofeiChatResponse;
import com.xiaoyi.aimodel.service.AgentExecutionService;
import com.xiaoyi.aimodel.service.XiaofeiChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class XiaofeiChatServiceTest {
    private static final String XIAOFEI_AGENT_ID = "01JSEED0001AGENTXFLY001";

    @Mock
    private AgentExecutionService agentExecutionService;

    private XiaofeiChatService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new XiaofeiChatService(agentExecutionService);
    }

    @Test
    void chatBuildsFixedAgentExecutionRequest() {
        when(agentExecutionService.execute(any())).thenReturn(AgentExecutionService.AgentExecutionResult.success(
            List.of("", "  ", "这是回复"),
            XIAOFEI_AGENT_ID,
            "persona-1",
            "zhipuai-coding-plan",
            "glm-5-turbo"
        ));

        XiaofeiChatResponse response = service.chat(new XiaofeiChatRequest(
            "  当前概览怎么样？  ",
            List.of(
                new XiaofeiChatRequest.HistoryItem("user", "  第一条消息  "),
                new XiaofeiChatRequest.HistoryItem("assistant", " 第一条回复 ")
            )
        ));

        assertEquals("这是回复", response.reply());

        ArgumentCaptor<AgentExecutionService.AgentExecutionRequest> requestCaptor =
            ArgumentCaptor.forClass(AgentExecutionService.AgentExecutionRequest.class);
        verify(agentExecutionService).execute(requestCaptor.capture());

        AgentExecutionService.AgentExecutionRequest executionRequest = requestCaptor.getValue();
        assertEquals("system", executionRequest.tenantId());
        assertEquals(XIAOFEI_AGENT_ID, executionRequest.agentId());
        assertEquals("zhipuai-coding-plan", executionRequest.providerCode());
        assertEquals("glm-5-turbo", executionRequest.modelCode());
        assertNotNull(executionRequest.conversationId());
        assertEquals(36, executionRequest.conversationId().length());
        assertEquals("overview", executionRequest.sourceType());
        assertNull(executionRequest.sourceConfigId());
        assertNull(executionRequest.sourceUserId());
        assertNull(executionRequest.businessContext());
        assertEquals("当前概览怎么样？", executionRequest.userMessage());
        assertEquals(List.of(
            Map.of("role", "user", "content", "第一条消息"),
            Map.of("role", "assistant", "content", "第一条回复")
        ), executionRequest.messageHistory());
    }

    @Test
    void chatRejectsBlankMessage() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            service.chat(new XiaofeiChatRequest("   ", List.of()))
        );

        assertEquals("message must not be blank", ex.getMessage());
    }

    @Test
    void chatRejectsInvalidHistoryRole() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            service.chat(new XiaofeiChatRequest(
                "你好",
                List.of(new XiaofeiChatRequest.HistoryItem("system", "不合法角色"))
            ))
        );

        assertEquals("history role must be user or assistant", ex.getMessage());
    }

    @Test
    void chatRejectsHistoryOverflow() {
        List<XiaofeiChatRequest.HistoryItem> history = java.util.stream.IntStream.range(0, 21)
            .mapToObj(index -> new XiaofeiChatRequest.HistoryItem("user", "msg-" + index))
            .toList();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            service.chat(new XiaofeiChatRequest("你好", history))
        );

        assertEquals("history must not contain more than 20 items", ex.getMessage());
    }

    @Test
    void chatRejectsBlankHistoryContent() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            service.chat(new XiaofeiChatRequest(
                "你好",
                List.of(new XiaofeiChatRequest.HistoryItem("user", "   "))
            ))
        );

        assertEquals("history content must not be blank", ex.getMessage());
    }

    @Test
    void chatFailsWhenAgentReturnsEmptyReplies() {
        when(agentExecutionService.execute(any())).thenReturn(AgentExecutionService.AgentExecutionResult.success(
            List.of(" ", ""),
            XIAOFEI_AGENT_ID,
            "persona-1",
            "zhipuai-coding-plan",
            "glm-5-turbo"
        ));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
            service.chat(new XiaofeiChatRequest("你好", List.of()))
        );

        assertEquals("agent returned empty reply", ex.getMessage());
    }
}
