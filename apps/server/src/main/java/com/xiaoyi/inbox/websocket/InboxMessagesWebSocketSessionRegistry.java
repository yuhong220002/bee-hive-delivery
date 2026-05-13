package com.xiaoyi.inbox.websocket;

import com.xiaoyi.inbox.config.InboxMessagesWebSocketProperties;
import io.micronaut.websocket.WebSocketSession;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@RequiredArgsConstructor
public class InboxMessagesWebSocketSessionRegistry {
    private final InboxMessagesWebSocketProperties properties;
    private final Map<String, InboxMessagesWebSocketSessionContext> sessions = new ConcurrentHashMap<>();

    public InboxMessagesWebSocketSessionContext register(WebSocketSession session) {
        long now = System.currentTimeMillis();
        InboxMessagesWebSocketSessionContext context = new InboxMessagesWebSocketSessionContext(
            session,
            now,
            now + properties.getAuthTimeout().toMillis()
        );
        sessions.put(session.getId(), context);
        return context;
    }

    public Optional<InboxMessagesWebSocketSessionContext> find(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public void touch(String sessionId) {
        InboxMessagesWebSocketSessionContext context = sessions.get(sessionId);
        if (context != null) {
            context.markActivity(System.currentTimeMillis());
        }
    }

    public void authenticate(String sessionId, String tenantId, String operatorId, String username, String activeTokenId) {
        InboxMessagesWebSocketSessionContext context = sessions.get(sessionId);
        if (context != null) {
            context.authenticate(tenantId, operatorId, username, activeTokenId, System.currentTimeMillis());
        }
    }

    public void remove(String sessionId) {
        sessions.remove(sessionId);
    }

    public Collection<InboxMessagesWebSocketSessionContext> snapshot() {
        return sessions.values();
    }
}
