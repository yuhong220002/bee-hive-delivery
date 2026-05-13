package com.xiaoyi.youzan.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.youzan.config.YouzanProperties;
import com.xiaoyi.youzan.dto.YouzanCredentials;
import com.xiaoyi.youzan.dto.YouzanTokenResponse;
import com.xiaoyi.youzan.exception.YouzanApiException;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Singleton
public class YouzanAccessTokenService {
    private static final String AUTHORIZE_TYPE = "silent";
    private static final long TOKEN_REFRESH_BUFFER_SECONDS = 300L;

    private final YouzanProperties properties;
    private final YouzanCredentialService credentialService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final Clock clock;
    private final Map<String, CachedAccessToken> tokenCache = new ConcurrentHashMap<>();

    public YouzanAccessTokenService(
        YouzanProperties properties,
        YouzanCredentialService credentialService,
        ObjectMapper objectMapper
    ) {
        this(
            properties,
            credentialService,
            objectMapper,
            Clock.systemUTC(),
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .build()
        );
    }

    public YouzanAccessTokenService(
        YouzanProperties properties,
        YouzanCredentialService credentialService,
        ObjectMapper objectMapper,
        Clock clock,
        HttpClient httpClient
    ) {
        this.properties = properties;
        this.credentialService = credentialService;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.httpClient = httpClient;
    }

    public YouzanTokenResponse fetchAccessToken(String tenantId) {
        CachedAccessToken cachedToken = tokenCache.get(tenantId);
        if (cachedToken != null && !cachedToken.isExpired(clock.instant())) {
            return cachedToken.response();
        }

        return requestAccessToken(tenantId);
    }

    public String getAccessToken(String tenantId) {
        return fetchAccessToken(tenantId).accessToken();
    }

    private YouzanTokenResponse requestAccessToken(String tenantId) {
        YouzanCredentials credentials = credentialService.getRequiredCredentials(tenantId);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("client_id", credentials.clientId());
        payload.put("client_secret", credentials.clientSecret());
        payload.put("authorize_type", AUTHORIZE_TYPE);
        payload.put("grant_id", credentials.grantId());

        try {
            String requestBody = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getAuthUrl()))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new YouzanApiException("request youzan token failed with status " + response.statusCode());
            }
            YouzanTokenResponse tokenResponse = objectMapper.readValue(response.body(), YouzanTokenResponse.class);
            if (!tokenResponse.isSuccess()) {
                throw new YouzanApiException("request youzan token failed: " + tokenResponse.errorMessage());
            }
            tokenCache.put(tenantId, new CachedAccessToken(tokenResponse, calculateExpiresAt(tokenResponse)));
            return tokenResponse;
        } catch (YouzanApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("request youzan token error tenantId={} error={}", tenantId, e.toString());
            throw new YouzanApiException("request youzan token failed", e);
        }
    }

    private Instant calculateExpiresAt(YouzanTokenResponse tokenResponse) {
        Long expires = tokenResponse.data() == null ? null : tokenResponse.data().expires();
        long ttlSeconds = expires == null ? 0L : expires;
        long safeTtlSeconds = Math.max(0L, ttlSeconds - TOKEN_REFRESH_BUFFER_SECONDS);
        return clock.instant().plusSeconds(safeTtlSeconds);
    }

    private record CachedAccessToken(YouzanTokenResponse response, Instant expiresAt) {
        private boolean isExpired(Instant now) {
            return !now.isBefore(expiresAt);
        }
    }
}
