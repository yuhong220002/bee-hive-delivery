package com.xiaoyi.youzan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.youzan.config.YouzanProperties;
import com.xiaoyi.youzan.exception.YouzanApiException;
import jakarta.inject.Singleton;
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
import java.util.stream.Collectors;

@Slf4j
@Singleton
public class YouzanApiClient {
    private final YouzanProperties properties;
    private final YouzanAccessTokenService accessTokenService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public YouzanApiClient(
        YouzanProperties properties,
        YouzanAccessTokenService accessTokenService,
        ObjectMapper objectMapper
    ) {
        this(
            properties,
            accessTokenService,
            objectMapper,
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .build()
        );
    }

    public YouzanApiClient(
        YouzanProperties properties,
        YouzanAccessTokenService accessTokenService,
        ObjectMapper objectMapper,
        HttpClient httpClient
    ) {
        this.properties = properties;
        this.accessTokenService = accessTokenService;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    public JsonNode callFormApi(String tenantId, String apiName, String version, Map<String, Object> params) {
        return callFormApi(tenantId, apiName, version, params, null);
    }

    public JsonNode callFormApi(String tenantId, String apiName, String version, Map<String, Object> params, String wrapperKey) {
        String accessToken = accessTokenService.getAccessToken(tenantId);
        return callFormApiWithToken(accessToken, apiName, version, params, wrapperKey);
    }

    public JsonNode callFormApiWithToken(
        String accessToken,
        String apiName,
        String version,
        Map<String, Object> params,
        String wrapperKey
    ) {
        Map<String, Object> requestPayload = new LinkedHashMap<>();
        if (wrapperKey != null && !wrapperKey.isBlank()) {
            try {
                requestPayload.put(wrapperKey, objectMapper.writeValueAsString(params == null ? Map.of() : params));
            } catch (Exception e) {
                throw new YouzanApiException("serialize youzan form payload failed", e);
            }
        } else if (params != null) {
            requestPayload.putAll(params);
        }
        String body = encodeForm(requestPayload);
        return sendPost(accessToken, apiName, version, body, "application/x-www-form-urlencoded");
    }

    public JsonNode callJsonApi(String tenantId, String apiName, String version, Object body) {
        String accessToken = accessTokenService.getAccessToken(tenantId);
        return callJsonApiWithToken(accessToken, apiName, version, body);
    }

    public JsonNode callJsonApiWithToken(String accessToken, String apiName, String version, Object body) {
        try {
            String requestBody = objectMapper.writeValueAsString(body == null ? Map.of() : body);
            return sendPost(accessToken, apiName, version, requestBody, "application/json");
        } catch (Exception e) {
            throw new YouzanApiException("serialize youzan json payload failed", e);
        }
    }

    private JsonNode sendPost(String accessToken, String apiName, String version, String body, String contentType) {
        validateInputs(accessToken, apiName, version);
        String url = buildApiUrl(accessToken, apiName, version);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", contentType)
                .timeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new YouzanApiException("call youzan api failed with status " + response.statusCode());
            }
            JsonNode result = objectMapper.readTree(response.body());
            if (result.has("gw_err_resp")) {
                throw new YouzanApiException("youzan api returned gw_err_resp: " + result.path("gw_err_resp").toString());
            }
            return result;
        } catch (YouzanApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("call youzan api error apiName={} version={} error={}", apiName, version, e.toString());
            throw new YouzanApiException("call youzan api failed", e);
        }
    }

    private String buildApiUrl(String accessToken, String apiName, String version) {
        String baseUrl = trimTrailingSlash(properties.getApiBaseUrl());
        return baseUrl + "/" + apiName + "/" + version + "?access_token="
            + URLEncoder.encode(accessToken, StandardCharsets.UTF_8);
    }

    private static String encodeForm(Map<String, Object> payload) {
        return payload.entrySet().stream()
            .filter(entry -> entry.getValue() != null)
            .map(entry -> URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8)
                + "=" + URLEncoder.encode(String.valueOf(entry.getValue()), StandardCharsets.UTF_8))
            .collect(Collectors.joining("&"));
    }

    private static String trimTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "https://open.youzanyun.com/api";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static void validateInputs(String accessToken, String apiName, String version) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new YouzanApiException("youzan access token is required");
        }
        if (apiName == null || apiName.isBlank()) {
            throw new YouzanApiException("youzan apiName is required");
        }
        if (version == null || version.isBlank()) {
            throw new YouzanApiException("youzan version is required");
        }
    }
}
