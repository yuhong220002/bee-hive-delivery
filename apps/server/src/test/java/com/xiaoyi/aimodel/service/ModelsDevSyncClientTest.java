package com.xiaoyi.aimodel.service;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xiaoyi.aimodel.exception.AiExternalSyncException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModelsDevSyncClientTest {
    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void fetch_shouldReturnNotModifiedOn304() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/models", exchange -> {
            exchange.getResponseHeaders().set("etag", "\"etag-304\"");
            exchange.sendResponseHeaders(304, -1);
            exchange.close();
        });
        server.start();

        ModelsDevSyncClient client = new ModelsDevSyncClient(
            HttpClient.newBuilder().build(),
            "http://localhost:" + server.getAddress().getPort() + "/models"
        );

        ModelsDevSyncClient.FetchResult result = client.fetch("\"old\"");

        assertEquals(true, result.notModified());
        assertEquals("\"etag-304\"", result.etag());
        assertNull(result.body());
    }

    @Test
    void fetch_shouldSendIfNoneMatchAndReturnBodyOn200() throws IOException {
        AtomicReference<String> ifNoneMatch = new AtomicReference<>();
        AtomicReference<String> userAgent = new AtomicReference<>();
        AtomicReference<String> accept = new AtomicReference<>();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/models", exchange -> {
            ifNoneMatch.set(exchange.getRequestHeaders().getFirst("If-None-Match"));
            userAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
            accept.set(exchange.getRequestHeaders().getFirst("Accept"));
            exchange.getResponseHeaders().set("etag", "\"etag-200\"");
            write(exchange, 200, "{\"ok\":true}");
        });
        server.start();

        ModelsDevSyncClient client = new ModelsDevSyncClient(
            HttpClient.newBuilder().build(),
            "http://localhost:" + server.getAddress().getPort() + "/models"
        );

        ModelsDevSyncClient.FetchResult result = client.fetch("\"old-etag\"");

        assertEquals("\"old-etag\"", ifNoneMatch.get());
        assertEquals(true, userAgent.get() != null && !userAgent.get().isBlank());
        assertEquals("application/json,text/plain,*/*", accept.get());
        assertEquals(false, result.notModified());
        assertEquals("\"etag-200\"", result.etag());
        assertEquals("{\"ok\":true}", result.body());
    }

    @Test
    void fetch_shouldThrowOnUnexpectedStatus() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/models", exchange -> write(exchange, 500, "boom"));
        server.start();

        ModelsDevSyncClient client = new ModelsDevSyncClient(
            HttpClient.newBuilder().build(),
            "http://localhost:" + server.getAddress().getPort() + "/models"
        );

        assertThrows(AiExternalSyncException.class, () -> client.fetch(null));
    }

    private void write(HttpExchange exchange, int status, String body) throws IOException {
        exchange.sendResponseHeaders(status, body.getBytes().length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body.getBytes());
        }
    }
}
