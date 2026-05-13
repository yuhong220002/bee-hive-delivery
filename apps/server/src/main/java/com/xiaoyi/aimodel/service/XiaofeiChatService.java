package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.XiaofeiChatRequest;
import com.xiaoyi.aimodel.dto.XiaofeiChatResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Singleton
@RequiredArgsConstructor
public class XiaofeiChatService {
    static final String XIAOFEI_AGENT_ID = "01JSEED0001AGENTXFLY001";
    static final String XIAOFEI_PROVIDER_CODE = "zhipuai-coding-plan";
    static final String XIAOFEI_MODEL_CODE = "glm-5-turbo";
    static final String XIAOFEI_PROVIDER_TYPE = "OPENAI_COMPATIBLE";
    private static final String SOURCE_TYPE = "overview";
    private static final int MAX_HISTORY_ITEMS = 20;
    private static final Set<String> ALLOWED_HISTORY_ROLES = Set.of("user", "assistant");

    private final AgentExecutionService agentExecutionService;

    public XiaofeiChatResponse chat(XiaofeiChatRequest request) {
        validateRequest(request);

        AgentExecutionService.AgentExecutionResult result = agentExecutionService.execute(
            new AgentExecutionService.AgentExecutionRequest(
                TenantConstants.SYSTEM_TENANT_ID,
                XIAOFEI_AGENT_ID,
                XIAOFEI_PROVIDER_CODE,
                XIAOFEI_MODEL_CODE,
                UUID.randomUUID().toString(),
                SOURCE_TYPE,
                null,
                null,
                request.message().trim(),
                null,
                normalizeHistory(request.messageHistory())
            )
        );

        return new XiaofeiChatResponse(extractReply(result));
    }

    private void validateRequest(XiaofeiChatRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("request is required");
        }
        if (request.message() == null || request.message().isBlank()) {
            throw new IllegalArgumentException("message must not be blank");
        }
        if (request.messageHistory() == null) {
            return;
        }
        if (request.messageHistory().size() > MAX_HISTORY_ITEMS) {
            throw new IllegalArgumentException("history must not contain more than 20 items");
        }
        for (int i = 0; i < request.messageHistory().size(); i++) {
            XiaofeiChatRequest.HistoryItem item = request.messageHistory().get(i);
            if (item == null) {
                throw new IllegalArgumentException("history item must not be null");
            }
            String role = item.role() == null ? null : item.role().trim();
            if (role == null || !ALLOWED_HISTORY_ROLES.contains(role)) {
                throw new IllegalArgumentException("history role must be user or assistant");
            }
            if (item.content() == null || item.content().isBlank()) {
                throw new IllegalArgumentException("history content must not be blank");
            }
        }
    }

    private List<Map<String, String>> normalizeHistory(List<XiaofeiChatRequest.HistoryItem> history) {
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        return history.stream()
            .map(item -> Map.of(
                "role", item.role().trim(),
                "content", item.content().trim()
            ))
            .toList();
    }

    private String extractReply(AgentExecutionService.AgentExecutionResult result) {
        if (result == null) {
            throw new IllegalStateException("agent execution returned no result");
        }
        if (result.status() != AgentExecutionService.Status.SUCCESS) {
            throw new IllegalStateException("agent execution failed: " + result.message());
        }
        return result.replies().stream()
            .filter(reply -> reply != null && !reply.isBlank())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("agent returned empty reply"));
    }
}
