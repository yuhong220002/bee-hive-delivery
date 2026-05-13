package com.xiaoyi.juzi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class JuziContactLookupService {
    private static final int DEFAULT_CHAT_LIST_PAGE_SIZE = 200;

    @Value("${juzi.api.base-url:https://aa-hub.ddregion.com}")
    private String apiBaseUrl;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    public Optional<LookupResult> resolveExternalUserId(String token, String chatId, String contactId) {
        Optional<LookupResult> conversationResult = getConversationByChatId(token, chatId);
        if (conversationResult.isPresent() && hasExternalUserId(conversationResult.get())) {
            return conversationResult;
        }

        Optional<LookupResult> contactResult = getContactByWxid(token, contactId);
        if (contactResult.isPresent() && hasExternalUserId(contactResult.get())) {
            return contactResult;
        }

        Optional<LookupResult> listResult = findConversationInChatList(token, chatId, DEFAULT_CHAT_LIST_PAGE_SIZE, 5);
        if (listResult.isPresent() && hasExternalUserId(listResult.get())) {
            return listResult;
        }
        return Optional.empty();
    }

    public Optional<LookupResult> getConversationByChatId(String token, String chatId) {
        if (isBlank(token) || isBlank(chatId)) {
            return Optional.empty();
        }
        Map<String, String> query = new LinkedHashMap<>();
        query.put("token", token);
        query.put("chatId", chatId);
        Optional<JsonNode> data = getJson("/chat/get", query, "juzi chat get", mask(chatId));
        return data.map(node -> new LookupResult(
            LookupSource.CHAT_GET,
            text(node, "chatId"),
            text(node, "wxid"),
            text(node, "externalUserId")
        ));
    }

    public Optional<LookupResult> getContactByWxid(String token, String contactId) {
        if (isBlank(token) || isBlank(contactId)) {
            return Optional.empty();
        }
        Map<String, String> query = new LinkedHashMap<>();
        query.put("token", token);
        query.put("current", "1");
        query.put("pageSize", "1");
        query.put("wxid", contactId);
        Optional<JsonNode> data = getJson("/contact/list", query, "juzi contact list", mask(contactId));
        if (data.isEmpty() || !data.get().isArray() || data.get().isEmpty()) {
            return Optional.empty();
        }
        JsonNode contact = data.get().get(0);
        return Optional.of(new LookupResult(
            LookupSource.CONTACT_LIST,
            text(contact, "chatId"),
            text(contact, "wxid"),
            text(contact, "externalUserId")
        ));
    }

    public Optional<LookupResult> findConversationInChatList(String token, String targetChatId, int pageSize, int maxPages) {
        if (isBlank(token) || isBlank(targetChatId)) {
            return Optional.empty();
        }
        String iterator = null;
        for (int i = 0; i < maxPages; i++) {
            Map<String, String> query = new LinkedHashMap<>();
            query.put("token", token);
            query.put("pageSize", String.valueOf(pageSize));
            if (!isBlank(iterator)) {
                query.put("iterator", iterator);
            }
            Optional<JsonNode> root = getRootJson("/chat/list", query, "juzi chat list", mask(targetChatId));
            if (root.isEmpty()) {
                return Optional.empty();
            }
            JsonNode chats = root.get().path("chats");
            if (chats.isArray()) {
                for (JsonNode chat : chats) {
                    if (targetChatId.equals(text(chat, "chatId"))) {
                        return Optional.of(new LookupResult(
                            LookupSource.CHAT_LIST,
                            text(chat, "chatId"),
                            text(chat, "wxid"),
                            text(chat, "externalUserId")
                        ));
                    }
                }
            }
            iterator = text(root.get(), "nextIterator");
            if (isBlank(iterator)) {
                break;
            }
        }
        return Optional.empty();
    }

    private boolean hasExternalUserId(LookupResult result) {
        return result != null && !isBlank(result.externalUserId());
    }

    private Optional<JsonNode> getJson(String path, Map<String, String> query, String action, String target) {
        return getRootJson(path, query, action, target).map(root -> root.path("data"));
    }

    private Optional<JsonNode> getRootJson(String path, Map<String, String> query, String action, String target) {
        try {
            String url = buildUrl(path, query);
            log.info("juzi lookup request action={} target={} url={}", action, target, url);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info(
                "juzi lookup response action={} status={} target={} body={}",
                action,
                response.statusCode(),
                target,
                response.body()
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return Optional.empty();
            }
            JsonNode root = objectMapper.readTree(response.body());
            if (root.path("code").asInt(-1) != 0) {
                return Optional.empty();
            }
            return Optional.of(root);
        } catch (Exception e) {
            log.warn("juzi lookup failed action={} target={} error={}", action, target, e.toString());
            return Optional.empty();
        }
    }

    private String buildUrl(String path, Map<String, String> query) {
        StringBuilder builder = new StringBuilder(apiBaseUrl).append(path);
        if (!query.isEmpty()) {
            builder.append("?");
            boolean first = true;
            for (Map.Entry<String, String> entry : query.entrySet()) {
                if (isBlank(entry.getValue())) {
                    continue;
                }
                if (!first) {
                    builder.append("&");
                }
                first = false;
                builder.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
                builder.append("=");
                builder.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }
        return builder.toString();
    }

    private String text(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || node.path(field).isMissingNode() || node.path(field).isNull()) {
            return null;
        }
        String value = node.path(field).asText();
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String mask(String value) {
        if (isBlank(value) || value.length() <= 6) {
            return value;
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 3);
    }

    public enum LookupSource {
        CHAT_GET,
        CONTACT_LIST,
        CHAT_LIST
    }

    public record LookupResult(
        LookupSource source,
        String chatId,
        String contactId,
        String externalUserId
    ) {
    }
}
