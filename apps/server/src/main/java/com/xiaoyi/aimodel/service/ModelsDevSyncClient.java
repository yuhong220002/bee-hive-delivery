package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.exception.AiExternalSyncException;
import jakarta.inject.Singleton;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Singleton
public class ModelsDevSyncClient {
    private static final String MODELS_DEV_URL = "https://models.dev/api.json";
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(30);
    private static final String DEFAULT_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36";
    private static final String DEFAULT_ACCEPT = "application/json,text/plain,*/*";

    private final HttpClient httpClient;
    private final String modelsDevUrl;

    public ModelsDevSyncClient() {
        this(HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build(), MODELS_DEV_URL);
    }

    ModelsDevSyncClient(HttpClient httpClient, String modelsDevUrl) {
        this.httpClient = httpClient;
        this.modelsDevUrl = modelsDevUrl;
    }

    public FetchResult fetch(String etag) {
        try {
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(URI.create(modelsDevUrl))
                .GET()
                .timeout(HTTP_TIMEOUT)
                .header("User-Agent", DEFAULT_USER_AGENT)
                .header("Accept", DEFAULT_ACCEPT);
            if (etag != null && !etag.isBlank()) {
                requestBuilder.header("If-None-Match", etag);
            }

            HttpResponse<String> response = httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            String latestEtag = response.headers().firstValue("etag").orElse(null);

            if (statusCode == 304) {
                return new FetchResult(true, latestEtag, null);
            }
            if (statusCode == 200) {
                return new FetchResult(false, latestEtag, response.body());
            }
            throw new AiExternalSyncException("Models.dev 返回异常状态码: " + statusCode);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AiExternalSyncException("请求 Models.dev 被中断", ex);
        } catch (IOException ex) {
            throw new AiExternalSyncException("请求 Models.dev 失败", ex);
        }
    }

    public record FetchResult(boolean notModified, String etag, String body) {
    }
}
