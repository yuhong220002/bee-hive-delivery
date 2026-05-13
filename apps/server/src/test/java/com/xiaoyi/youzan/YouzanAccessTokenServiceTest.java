package com.xiaoyi.youzan;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.youzan.config.YouzanProperties;
import com.xiaoyi.youzan.dto.YouzanCredentials;
import com.xiaoyi.youzan.dto.YouzanTokenResponse;
import com.xiaoyi.youzan.exception.YouzanCredentialNotFoundException;
import com.xiaoyi.youzan.service.YouzanAccessTokenService;
import com.xiaoyi.youzan.service.YouzanCredentialService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class YouzanAccessTokenServiceTest {
    @Mock
    private YouzanCredentialService credentialService;
    @Mock
    private HttpClient httpClient;
    @Mock
    private HttpResponse<String> httpResponse;

    private ObjectMapper objectMapper;
    private YouzanProperties properties;
    private MutableClock clock;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        objectMapper = new ObjectMapper();
        properties = new YouzanProperties();
        properties.setAuthUrl("https://open.youzanyun.com/auth/token");
        properties.setReadTimeoutSeconds(30);
        clock = new MutableClock(Instant.parse("2026-03-20T10:00:00Z"));
    }

    @Test
    void fetchAccessTokenShouldSendSilentGrantRequest() throws Exception {
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn("""
            {"success":true,"code":200,"data":{"access_token":"token-1","refresh_token":"refresh-1","expires":3600}}
            """);
        when(credentialService.getRequiredCredentials("tenant-a"))
            .thenReturn(new YouzanCredentials("client-id", "client-secret", "123456"));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        YouzanAccessTokenService service = new YouzanAccessTokenService(properties, credentialService, objectMapper, clock, httpClient);

        YouzanTokenResponse response = service.fetchAccessToken("tenant-a");

        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any(HttpResponse.BodyHandler.class));
        HttpRequest request = requestCaptor.getValue();
        String body = readBody(request);

        assertEquals("token-1", response.accessToken());
        assertEquals("https://open.youzanyun.com/auth/token", request.uri().toString());
        assertEquals("application/json", request.headers().firstValue("Content-Type").orElseThrow());
        assertTrue(body.contains("\"authorize_type\":\"silent\""));
        assertTrue(body.contains("\"grant_id\":\"123456\""));
        assertTrue(!body.contains("\"refresh\""));
    }

    @Test
    void fetchAccessTokenShouldReuseCachedTokenBeforeExpiry() throws Exception {
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn("""
            {"success":true,"code":200,"data":{"access_token":"token-1","refresh_token":"refresh-1","expires":3600}}
            """);
        when(credentialService.getRequiredCredentials("tenant-a"))
            .thenReturn(new YouzanCredentials("client-id", "client-secret", "123456"));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        YouzanAccessTokenService service = new YouzanAccessTokenService(properties, credentialService, objectMapper, clock, httpClient);

        String first = service.getAccessToken("tenant-a");
        String second = service.getAccessToken("tenant-a");

        assertEquals("token-1", first);
        assertEquals("token-1", second);
        verify(httpClient, times(1)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    void fetchAccessTokenShouldRefreshAfterCacheExpiry() throws Exception {
        @SuppressWarnings("unchecked")
        HttpResponse<String> secondResponse = org.mockito.Mockito.mock(HttpResponse.class);
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn("""
            {"success":true,"code":200,"data":{"access_token":"token-1","refresh_token":"refresh-1","expires":3600}}
            """);
        when(secondResponse.statusCode()).thenReturn(200);
        when(secondResponse.body()).thenReturn("""
            {"success":true,"code":200,"data":{"access_token":"token-2","refresh_token":"refresh-2","expires":3600}}
            """);
        when(credentialService.getRequiredCredentials("tenant-a"))
            .thenReturn(new YouzanCredentials("client-id", "client-secret", "123456"));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenReturn(httpResponse)
            .thenReturn(secondResponse);
        YouzanAccessTokenService service = new YouzanAccessTokenService(properties, credentialService, objectMapper, clock, httpClient);

        String first = service.getAccessToken("tenant-a");
        clock.setInstant(clock.instant().plusSeconds(3301));
        String second = service.getAccessToken("tenant-a");

        assertEquals("token-1", first);
        assertEquals("token-2", second);
        verify(httpClient, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    void fetchAccessTokenShouldFailWhenConfigMissing() {
        when(credentialService.getRequiredCredentials("tenant-a"))
            .thenThrow(new YouzanCredentialNotFoundException("missing"));
        YouzanAccessTokenService service = new YouzanAccessTokenService(properties, credentialService, objectMapper, clock, httpClient);

        YouzanCredentialNotFoundException exception = assertThrows(
            YouzanCredentialNotFoundException.class,
            () -> service.fetchAccessToken("tenant-a")
        );

        assertTrue(exception.getMessage().contains("missing"));
    }

    private static String readBody(HttpRequest request) {
        BodyPublisherProbe probe = new BodyPublisherProbe();
        request.bodyPublisher().orElseThrow().subscribe(probe);
        return probe.body();
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant current) {
            this.current = current;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }

        private void setInstant(Instant instant) {
            this.current = instant;
        }
    }
}
