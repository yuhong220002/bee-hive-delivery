package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xiaoyi.aimodel.dto.AiUsageMetadata;
import com.xiaoyi.aimodel.service.AgentExecutionService;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import com.xiaoyi.inbox.repository.InboxCustomerProfileRepository;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class SidebarSuggestionGenerationService {
    private static final int MAX_SUGGESTIONS = 3;
    private static final int MAX_TEXT_CODE_POINTS = 60;
    private static final String SOURCE_TYPE = "INBOX_SIDEBAR";
    private static final String DEFAULT_FAILURE_REASON = "sidebar_suggestion_generation_failed";
    private static final String USER_MESSAGE = """
        请基于提供的 insight、客户最近消息、最近一条人工或 AI 外呼以及客户侧边栏画像，生成给人工客服参考的话术建议。
        仅输出 JSON，不要解释，不要使用 Markdown。
        输出必须是数组，最多 3 条。
        每条字段固定为：text、toneLabel、useWhen、notFor。
        text 必须是中文且不超过 60 个中文字符。
        建议只可作为人工参考，不要承诺已经退款、已经催单、已经登记、已经补发等执行结果。
        """;

    private final AgentExecutionService agentExecutionService;
    private final ChatMessageRepository chatMessageRepository;
    private final InboxCustomerProfileRepository inboxCustomerProfileRepository;
    private final SidebarRefreshEligibilityService eligibilityService;
    private final ObjectMapper objectMapper;

    public GenerationResult generate(GenerationRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        if (request.claimState() != InboxSidebarClaimState.CLAIMED) {
            return GenerationResult.hidden();
        }

        try {
            String businessContext = buildBusinessContext(request);
            AgentExecutionService.AgentExecutionResult executionResult = agentExecutionService.executeStyleOnly(
                new AgentExecutionService.AgentExecutionRequest(
                    request.tenantId(),
                    request.agentId(),
                    request.providerCode(),
                    request.modelCode(),
                    request.conversationKey(),
                    SOURCE_TYPE,
                    null,
                    null,
                    USER_MESSAGE,
                    businessContext,
                    List.of()
                )
            );
            String rawContent = executionResult.replies().isEmpty() ? "[]" : executionResult.replies().getFirst();
            return GenerationResult.ready(serializeSuggestions(normalizeSuggestions(rawContent)), executionResult.usage());
        } catch (Exception ex) {
            log.warn(
                "sidebar suggestion generation failed tenantId={} conversationKey={} customerKey={} reason={}",
                request.tenantId(),
                request.conversationKey(),
                request.customerKey(),
                ex.getMessage()
            );
            String failureReason = ex.getMessage() == null || ex.getMessage().isBlank()
                ? DEFAULT_FAILURE_REASON
                : ex.getMessage();
            return GenerationResult.failed(failureReason, null);
        }
    }

    private String buildBusinessContext(GenerationRequest request) throws JsonProcessingException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("humanReferenceOnly", true);
        root.put("maxSuggestions", MAX_SUGGESTIONS);
        root.put("maxTextLength", MAX_TEXT_CODE_POINTS);
        root.set("insight", parseJsonOrText(request.insightJson()));
        root.put("latestEligibleCustomerMessage", findLatestEligibleCustomerMessage(request.tenantId(), request.conversationKey()));
        root.set("latestOutbound", buildLatestOutboundNode(request.tenantId(), request.conversationKey()));
        root.set("profile", objectMapper.valueToTree(InboxSidebarProfileResponse.from(findProfile(request.tenantId(), request.customerKey()), null)));
        return objectMapper.writeValueAsString(root);
    }

    private InboxCustomerProfile findProfile(String tenantId, String customerKey) {
        if (customerKey == null || customerKey.isBlank()) {
            return null;
        }
        return inboxCustomerProfileRepository.findByCustomerKeyAndTenantId(customerKey, tenantId).orElse(null);
    }

    private String findLatestEligibleCustomerMessage(String tenantId, String conversationKey) {
        for (ChatMessage message : loadConversationMessages(tenantId, conversationKey)) {
            SidebarRefreshEligibilityService.EligibilityResult eligibility = eligibilityService.evaluate(message);
            if (eligibility.eligible()) {
                return eligibility.normalizedText();
            }
        }
        return null;
    }

    private JsonNode buildLatestOutboundNode(String tenantId, String conversationKey) {
        for (ChatMessage message : loadConversationMessages(tenantId, conversationKey)) {
            if (!isEligibleOutbound(message)) {
                continue;
            }
            ObjectNode outbound = objectMapper.createObjectNode();
            outbound.put("role", message.getSenderRole() == ChatSenderRole.AGENT ? "agent" : "ai");
            outbound.put("text", normalizeText(message.getTextContent()));
            return outbound;
        }
        return objectMapper.getNodeFactory().nullNode();
    }

    private List<ChatMessage> loadConversationMessages(String tenantId, String conversationKey) {
        if (tenantId == null || tenantId.isBlank() || conversationKey == null || conversationKey.isBlank()) {
            return List.of();
        }
        return chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc(conversationKey, tenantId);
    }

    private boolean isEligibleOutbound(ChatMessage message) {
        if (message == null) {
            return false;
        }
        if (message.getDirection() != ChatMessageDirection.OUTBOUND) {
            return false;
        }
        if (message.getSenderRole() != ChatSenderRole.AGENT && message.getSenderRole() != ChatSenderRole.AI) {
            return false;
        }
        if (Boolean.TRUE.equals(message.getRecalled())) {
            return false;
        }
        if (message.getMessageType() != ChatMessageType.TEXT) {
            return false;
        }
        return normalizeText(message.getTextContent()) != null;
    }

    private JsonNode parseJsonOrText(String value) {
        if (value == null || value.isBlank()) {
            return objectMapper.getNodeFactory().nullNode();
        }
        try {
            return objectMapper.readTree(value);
        } catch (JsonProcessingException ignored) {
            return objectMapper.getNodeFactory().textNode(value);
        }
    }

    private List<SuggestionItem> normalizeSuggestions(String rawContent) throws JsonProcessingException {
        JsonNode root = extractSuggestionRoot(rawContent);
        JsonNode arrayNode = root;
        if (root.isObject() && root.has("suggestions")) {
            arrayNode = root.get("suggestions");
        }
        if (!(arrayNode instanceof ArrayNode suggestionsArray)) {
            throw new IllegalStateException("sidebar suggestions output must be a JSON array or suggestions object");
        }

        List<SuggestionItem> suggestions = new ArrayList<>();
        for (JsonNode itemNode : suggestionsArray) {
            String text = limitText(readString(itemNode, "text"), MAX_TEXT_CODE_POINTS);
            if (text == null) {
                continue;
            }
            suggestions.add(new SuggestionItem(
                text,
                defaultString(readString(itemNode, "toneLabel")),
                defaultString(readString(itemNode, "useWhen")),
                defaultString(readString(itemNode, "notFor"))
            ));
            if (suggestions.size() == MAX_SUGGESTIONS) {
                break;
            }
        }
        return suggestions;
    }

    private JsonNode extractSuggestionRoot(String rawContent) throws JsonProcessingException {
        String sanitized = sanitizeModelOutput(rawContent);
        try {
            return objectMapper.readTree(sanitized);
        } catch (JsonProcessingException ignored) {
            int arrayStart = sanitized.indexOf('[');
            int arrayEnd = sanitized.lastIndexOf(']');
            if (arrayStart >= 0 && arrayEnd > arrayStart) {
                return objectMapper.readTree(sanitized.substring(arrayStart, arrayEnd + 1));
            }
            int objectStart = sanitized.indexOf('{');
            int objectEnd = sanitized.lastIndexOf('}');
            if (objectStart >= 0 && objectEnd > objectStart) {
                return objectMapper.readTree(sanitized.substring(objectStart, objectEnd + 1));
            }
            throw ignored;
        }
    }

    private String sanitizeModelOutput(String rawContent) {
        String normalized = rawContent == null ? "[]" : rawContent.trim();
        if (normalized.startsWith("```") && normalized.endsWith("```")) {
            String withoutFence = normalized.substring(3, normalized.length() - 3).trim();
            int firstLineBreak = withoutFence.indexOf('\n');
            if (firstLineBreak >= 0) {
                String firstLine = withoutFence.substring(0, firstLineBreak).trim();
                if (!firstLine.startsWith("[") && !firstLine.startsWith("{")) {
                    return withoutFence.substring(firstLineBreak + 1).trim();
                }
            }
            return withoutFence;
        }
        return normalized;
    }

    private String serializeSuggestions(List<SuggestionItem> suggestions) throws JsonProcessingException {
        return objectMapper.writeValueAsString(suggestions);
    }

    private String readString(JsonNode node, String fieldName) {
        if (node == null || !node.has(fieldName) || node.get(fieldName).isNull()) {
            return null;
        }
        return normalizeText(node.get(fieldName).asText());
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.replaceAll("\\s+", " ").trim();
        return normalized.isBlank() ? null : normalized;
    }

    private String limitText(String value, int maxCodePoints) {
        String normalized = normalizeText(value);
        if (normalized == null) {
            return null;
        }
        if (normalized.codePointCount(0, normalized.length()) <= maxCodePoints) {
            return normalized;
        }
        int endIndex = normalized.offsetByCodePoints(0, maxCodePoints);
        return normalized.substring(0, endIndex);
    }

    public record GenerationRequest(
        String tenantId,
        String conversationKey,
        String customerKey,
        InboxSidebarClaimState claimState,
        String agentId,
        String providerCode,
        String modelCode,
        String insightJson
    ) {
    }

    public record GenerationResult(
        InboxSidebarSuggestedRepliesState state,
        String payloadJson,
        String failureReason,
        AiUsageMetadata usage
    ) {
        static GenerationResult hidden() {
            return new GenerationResult(InboxSidebarSuggestedRepliesState.HIDDEN, "[]", null, null);
        }

        static GenerationResult ready(String payloadJson, AiUsageMetadata usage) {
            return new GenerationResult(InboxSidebarSuggestedRepliesState.READY, payloadJson, null, usage);
        }

        static GenerationResult failed(String failureReason, AiUsageMetadata usage) {
            return new GenerationResult(InboxSidebarSuggestedRepliesState.FAILED, "[]", failureReason, usage);
        }
    }

    @Serdeable
    public record SuggestionItem(String text, String toneLabel, String useWhen, String notFor) {
    }
}
