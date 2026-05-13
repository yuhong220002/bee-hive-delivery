package com.xiaoyi.youzan;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.youzan.config.YouzanProperties;
import com.xiaoyi.youzan.service.YouzanAccessTokenService;
import com.xiaoyi.youzan.service.YouzanApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class YouzanApiClientTest {
    @Mock
    private YouzanAccessTokenService accessTokenService;
    @Mock
    private HttpClient httpClient;
    @Mock
    private HttpResponse<String> httpResponse;

    private ObjectMapper objectMapper;
    private YouzanProperties properties;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        objectMapper = new ObjectMapper();
        properties = new YouzanProperties();
        properties.setApiBaseUrl("https://open.youzanyun.com/api");
        properties.setReadTimeoutSeconds(30);
    }

    @Test
    void callFormApiShouldWrapParamsIntoWrapperKey() throws Exception {
        when(accessTokenService.getAccessToken("tenant-a")).thenReturn("token-1");
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn("{" + "\"success\":true}" );
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        YouzanApiClient client = new YouzanApiClient(properties, accessTokenService, objectMapper, httpClient);

        JsonNode result = client.callFormApi("tenant-a", "youzan.item.search", "1.0.0", Map.of("page_no", 1), "param");

        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any(HttpResponse.BodyHandler.class));
        HttpRequest request = requestCaptor.getValue();
        String body = readBody(request);

        assertTrue(result.path("success").asBoolean());
        assertEquals("https://open.youzanyun.com/api/youzan.item.search/1.0.0?access_token=token-1", request.uri().toString());
        assertEquals("application/x-www-form-urlencoded", request.headers().firstValue("Content-Type").orElseThrow());
        assertTrue(body.contains("param=%7B%22page_no%22%3A1%7D"));
    }

    @Test
    void callJsonApiShouldSendJsonBody() throws Exception {
        when(accessTokenService.getAccessToken("tenant-a")).thenReturn("token-2");
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn("{" + "\"code\":0}" );
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        YouzanApiClient client = new YouzanApiClient(properties, accessTokenService, objectMapper, httpClient);

        JsonNode result = client.callJsonApi("tenant-a", "youzan.item.base.search", "1.0.0", Map.of("page_no", 2));

        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any(HttpResponse.BodyHandler.class));
        HttpRequest request = requestCaptor.getValue();
        String body = readBody(request);

        assertEquals(0, result.path("code").asInt());
        assertEquals("application/json", request.headers().firstValue("Content-Type").orElseThrow());
        assertTrue(body.contains("\"page_no\":2"));
    }

    @Test
    void callFormApiShouldSkipNullValues() throws Exception {
        when(accessTokenService.getAccessToken("tenant-a")).thenReturn("token-3");
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn("{" + "\"success\":true}" );
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);
        YouzanApiClient client = new YouzanApiClient(properties, accessTokenService, objectMapper, httpClient);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("page_no", 1);
        params.put("buyer_id", null);

        client.callFormApi("tenant-a", "youzan.item.search", "1.0.0", params);

        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any(HttpResponse.BodyHandler.class));
        String body = readBody(requestCaptor.getValue());

        assertTrue(body.contains("page_no=1"));
        assertFalse(body.contains("buyer_id"));
    }

    private static String readBody(HttpRequest request) {
        BodyPublisherProbe probe = new BodyPublisherProbe();
        request.bodyPublisher().orElseThrow().subscribe(probe);
        return probe.body();
    }
}
