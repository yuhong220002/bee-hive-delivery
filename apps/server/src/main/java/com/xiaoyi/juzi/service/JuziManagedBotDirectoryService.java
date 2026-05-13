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

@Slf4j
@Singleton
@RequiredArgsConstructor
public class JuziManagedBotDirectoryService {
    @Value("${juzi.api.base-url:https://aa-hub.ddregion.com}")
    private String apiBaseUrl;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    public Map<String, ManagedBot> listBotsByToken(String token) {
        if (isBlank(token)) {
            return Map.of();
        }

        try {
            String url = buildUrl("/bot/list", Map.of("token", token));
            log.info("juzi managed bot list request token={} url={}", mask(token), url);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            log.info(
                "juzi managed bot list response token={} status={} body={}",
                mask(token),
                response.statusCode(),
                response.body()
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return Map.of();
            }

            JsonNode root = objectMapper.readTree(response.body());
            if (root.path("code").asInt(-1) != 0) {
                return Map.of();
            }

            JsonNode data = root.path("data");
            if (!data.isArray()) {
                return Map.of();
            }

            Map<String, ManagedBot> result = new LinkedHashMap<>();
            for (JsonNode item : data) {
                String id = text(item, "id");
                if (isBlank(id)) {
                    continue;
                }
                result.put(id, new ManagedBot(
                    id,
                    text(item, "wxid"),
                    text(item, "weixin"),
                    text(item, "nickName"),
                    text(item, "avatar"),
                    item.path("online").asBoolean(false)
                ));
            }
            return result;
        } catch (Exception e) {
            log.warn("juzi managed bot list failed token={} error={}", mask(token), e.toString());
            return Map.of();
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

    public record ManagedBot(
        String id,
        String wxid,
        String weixin,
        String nickName,
        String avatar,
        boolean online
    ) {
    }
}
