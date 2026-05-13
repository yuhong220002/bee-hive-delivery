package com.xiaoyi.juzi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.annotation.Nullable;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class JuziMessageService {
    @Value("${juzi.api.base-url:https://aa-hub.ddregion.com}")
    private String apiBaseUrl;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    public String sendMessage(String chatId, String text, String token) {
        return sendMessageWithResult(chatId, text, token, null).summary();
    }

    public String sendMessageByWecom(String wecomUserId, String externalUserId, String text, String token) {
        return sendMessageByWecomWithResult(wecomUserId, externalUserId, text, token, null).summary();
    }

    public SendResult sendMessageWithResult(String chatId, String text, String token, @Nullable String externalRequestId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("token", token);
        body.put("chatId", chatId);
        body.put("messageType", 0);
        body.put("payload", Map.of("text", text));
        if (externalRequestId != null && !externalRequestId.isBlank()) {
            body.put("externalRequestId", externalRequestId.trim());
        }
        return send(body, "send", chatId, text, token);
    }

    public SendResult sendMessageByWecomWithResult(String wecomUserId, String externalUserId, String text, String token, @Nullable String externalRequestId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("token", token);
        body.put("wecomUserId", wecomUserId);
        body.put("externalUserId", externalUserId);
        body.put("messageType", 0);
        body.put("payload", Map.of("text", text));
        if (externalRequestId != null && !externalRequestId.isBlank()) {
            body.put("externalRequestId", externalRequestId.trim());
        }
        return sendByWecom(body, wecomUserId, externalUserId, text, token);
    }

    public String sendGroupMessage(String chatId, String text, String token) {
        return sendGroupMessageWithResult(chatId, text, token, null).summary();
    }

    public SendResult sendGroupMessageWithResult(String chatId, String text, String token, @Nullable String externalRequestId) {
        return sendMessageWithResult(chatId, text, token, externalRequestId);
    }

    private SendResult sendByWecom(Map<String, Object> body, String wecomUserId, String externalUserId, String text, String token) {
        try {
            String requestBody = objectMapper.writeValueAsString(body);
            String url = apiBaseUrl + "/message/sendByWecom";
            log.info(
                "juzi message sending action=sendByWecom wecomUserId={} externalUserId={} token={} text={} url={} body={}",
                wecomUserId,
                externalUserId,
                token,
                text,
                url,
                requestBody
            );
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            SendResult result = buildSendResult(response, response.body());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info(
                    "juzi message sent action=sendByWecom status={} wecomUserId={} externalUserId={} token={} body={}",
                    response.statusCode(),
                    wecomUserId,
                    externalUserId,
                    token,
                    response.body()
                );
            } else {
                log.warn(
                    "juzi message send failed action=sendByWecom status={} wecomUserId={} externalUserId={} token={} responseBody={} requestBody={}",
                    response.statusCode(),
                    wecomUserId,
                    externalUserId,
                    token,
                    response.body(),
                    requestBody
                );
            }
            return result;
        } catch (Exception e) {
            log.error(
                "juzi message send error action=sendByWecom wecomUserId={} externalUserId={} token={} text={} error={}",
                wecomUserId,
                externalUserId,
                token,
                text,
                e.toString()
            );
            return SendResult.error(null, "发送消息异常: " + e.getMessage(), null);
        }
    }

    private SendResult send(Map<String, Object> body, String action, String chatId, String text, String token) {
        try {
            String requestBody = objectMapper.writeValueAsString(body);
            String url = apiBaseUrl + "/message/send";
            log.info(
                "juzi message sending action={} chatId={} token={} text={} url={} body={}",
                action,
                chatId,
                token,
                text,
                url,
                requestBody
            );
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            SendResult result = buildSendResult(response, response.body());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info(
                    "juzi message sent action={} status={} chatId={} token={} body={}",
                    action,
                    response.statusCode(),
                    chatId,
                    token,
                    response.body()
                );
            } else {
                log.warn(
                    "juzi message send failed action={} status={} chatId={} token={} responseBody={} requestBody={}",
                    action,
                    response.statusCode(),
                    chatId,
                    token,
                    response.body(),
                    requestBody
                );
            }
            return result;
        } catch (Exception e) {
            log.error(
                "juzi message send error action={} chatId={} token={} text={} error={}",
                action,
                chatId,
                token,
                text,
                e.toString()
            );
            return SendResult.error(null, "发送消息异常: " + e.getMessage(), null);
        }
    }

    private SendResult buildSendResult(HttpResponse<String> response, String responseBody) {
        int statusCode = response.statusCode();
        String requestId = null;
        String errorCode = null;
        String errorMessage = responseBody;
        boolean success = statusCode >= 200 && statusCode < 300;

        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode data = root.path("data");
            requestId = textOf(root, "requestId");
            if (requestId == null) {
                requestId = textOf(data, "requestId");
            }
            String errCodeText = textOf(root, "errcode");
            if (errCodeText == null) {
                errCodeText = textOf(root, "code");
            }
            errorCode = errCodeText;
            String message = textOf(root, "errmsg");
            if (message == null) {
                message = textOf(root, "message");
            }
            if (message != null) {
                errorMessage = message;
            }
            if (errCodeText != null && !errCodeText.isBlank()) {
                success = success && ("0".equals(errCodeText.trim()) || "200".equals(errCodeText.trim()));
            }
        } catch (Exception ignored) {
            // ignore body parse failure and fall back to HTTP status + raw body
        }

        return success
            ? SendResult.success(requestId, responseBody)
            : SendResult.error(errorCode, errorMessage, requestId);
    }

    private String textOf(JsonNode node, String fieldName) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        JsonNode value = node.get(fieldName);
        if (value == null || value.isNull() || value.isMissingNode()) {
            return null;
        }
        String text = value.asText(null);
        return text == null || text.isBlank() ? null : text.trim();
    }

    public record SendResult(boolean success, String requestId, String errorCode, String errorMessage, String rawBody) {
        public static SendResult success(String requestId, String rawBody) {
            return new SendResult(true, requestId, null, null, rawBody);
        }

        public static SendResult error(String errorCode, String errorMessage, String requestId) {
            return new SendResult(false, requestId, errorCode, errorMessage, null);
        }

        public String summary() {
            if (success) {
                return "requestId=" + (requestId == null ? "" : requestId);
            }
            return errorMessage == null ? "发送失败" : errorMessage;
        }
    }
}
