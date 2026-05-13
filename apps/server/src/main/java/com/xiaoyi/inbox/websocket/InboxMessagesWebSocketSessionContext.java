package com.xiaoyi.inbox.websocket;

import io.micronaut.websocket.WebSocketSession;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

final class InboxMessagesWebSocketSessionContext {
    private final WebSocketSession session;
    private final Map<String, InboxMessagesWebSocketProtocol.Ack> acknowledgedCommands = new ConcurrentHashMap<>();
    private volatile long authDeadlineAt;
    private volatile long lastActivityAt;
    private volatile long lastHeartbeatAt;
    private volatile String tenantId;
    private volatile String operatorId;
    private volatile String username;
    private volatile String activeTokenId;

    InboxMessagesWebSocketSessionContext(WebSocketSession session, long now, long authDeadlineAt) {
        this.session = session;
        this.authDeadlineAt = authDeadlineAt;
        this.lastActivityAt = now;
        this.lastHeartbeatAt = now;
    }

    WebSocketSession getSession() {
        return session;
    }

    String getSessionId() {
        return session.getId();
    }

    boolean isAuthenticated() {
        return tenantId != null && operatorId != null;
    }

    String getTenantId() {
        return tenantId;
    }

    String getOperatorId() {
        return operatorId;
    }

    String getUsername() {
        return username;
    }

    String getActiveTokenId() {
        return activeTokenId;
    }

    long getAuthDeadlineAt() {
        return authDeadlineAt;
    }

    void setAuthDeadlineAt(long authDeadlineAt) {
        this.authDeadlineAt = authDeadlineAt;
    }

    long getLastActivityAt() {
        return lastActivityAt;
    }

    long getLastHeartbeatAt() {
        return lastHeartbeatAt;
    }

    void markActivity(long now) {
        this.lastActivityAt = now;
    }

    void markHeartbeat(long now) {
        this.lastHeartbeatAt = now;
    }

    void authenticate(String tenantId, String operatorId, String username, String activeTokenId, long now) {
        this.tenantId = tenantId;
        this.operatorId = operatorId;
        this.username = username;
        this.activeTokenId = activeTokenId;
        this.lastActivityAt = now;
        this.lastHeartbeatAt = now;
    }

    Optional<InboxMessagesWebSocketProtocol.Ack> findAcknowledgedCommand(String clientCommandId) {
        if (clientCommandId == null || clientCommandId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(acknowledgedCommands.get(clientCommandId.trim()));
    }

    void rememberAcknowledgedCommand(String clientCommandId, InboxMessagesWebSocketProtocol.Ack ack) {
        if (clientCommandId == null || clientCommandId.isBlank() || ack == null) {
            return;
        }
        acknowledgedCommands.putIfAbsent(clientCommandId.trim(), ack);
    }
}
