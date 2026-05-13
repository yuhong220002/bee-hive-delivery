package com.xiaoyi.juzi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xiaoyi.juzi.service.JuziContactLookupService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JuziContactLookupServiceTest {
    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void shouldResolveExternalUserIdFromChatGetFirst() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/get", exchange -> respond(exchange, "{\"code\":0,\"data\":{\"chatId\":\"chat-1\",\"wxid\":\"contact-1\",\"externalUserId\":\"ext-1\"}}"));
        server.createContext("/contact/list", exchange -> respond(exchange, "{\"code\":0,\"data\":[]}"));
        server.createContext("/chat/list", exchange -> respond(exchange, "{\"code\":0,\"chats\":[]}"));
        server.start();

        JuziContactLookupService service = new JuziContactLookupService(new ObjectMapper());
        setBaseUrl(service, "http://127.0.0.1:" + server.getAddress().getPort());

        Optional<JuziContactLookupService.LookupResult> result = service.resolveExternalUserId("token-1", "chat-1", "contact-1");

        assertTrue(result.isPresent());
        assertEquals(JuziContactLookupService.LookupSource.CHAT_GET, result.get().source());
        assertEquals("ext-1", result.get().externalUserId());
    }

    @Test
    void shouldFallbackToContactListWhenChatGetMissingExternalUserId() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/get", exchange -> respond(exchange, "{\"code\":0,\"data\":{\"chatId\":\"chat-1\",\"wxid\":\"contact-1\",\"externalUserId\":\"\"}}"));
        server.createContext("/contact/list", exchange -> respond(exchange, "{\"code\":0,\"data\":[{\"chatId\":\"chat-1\",\"wxid\":\"contact-1\",\"externalUserId\":\"ext-2\"}]}"));
        server.createContext("/chat/list", exchange -> respond(exchange, "{\"code\":0,\"chats\":[]}"));
        server.start();

        JuziContactLookupService service = new JuziContactLookupService(new ObjectMapper());
        setBaseUrl(service, "http://127.0.0.1:" + server.getAddress().getPort());

        Optional<JuziContactLookupService.LookupResult> result = service.resolveExternalUserId("token-1", "chat-1", "contact-1");

        assertTrue(result.isPresent());
        assertEquals(JuziContactLookupService.LookupSource.CONTACT_LIST, result.get().source());
        assertEquals("ext-2", result.get().externalUserId());
    }

    @Test
    void shouldFallbackToChatListWhenOtherLookupsMiss() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/get", exchange -> respond(exchange, "{\"code\":0,\"data\":{\"chatId\":\"chat-1\",\"wxid\":\"contact-1\"}}"));
        server.createContext("/contact/list", exchange -> respond(exchange, "{\"code\":0,\"data\":[]}"));
        server.createContext("/chat/list", exchange -> respond(exchange, "{\"code\":0,\"chats\":[{\"chatId\":\"chat-1\",\"wxid\":\"contact-1\",\"externalUserId\":\"ext-3\"}],\"nextIterator\":null}"));
        server.start();

        JuziContactLookupService service = new JuziContactLookupService(new ObjectMapper());
        setBaseUrl(service, "http://127.0.0.1:" + server.getAddress().getPort());

        Optional<JuziContactLookupService.LookupResult> result = service.resolveExternalUserId("token-1", "chat-1", "contact-1");

        assertTrue(result.isPresent());
        assertEquals(JuziContactLookupService.LookupSource.CHAT_LIST, result.get().source());
        assertEquals("ext-3", result.get().externalUserId());
    }

    private void setBaseUrl(JuziContactLookupService service, String baseUrl) throws Exception {
        Field field = JuziContactLookupService.class.getDeclaredField("apiBaseUrl");
        field.setAccessible(true);
        field.set(service, baseUrl);
    }

    private void respond(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bytes);
        }
    }
}
