package com.xiaoyi.inbox.websocket;

import com.xiaoyi.inbox.config.InboxMessagesWebSocketProperties;
import io.micronaut.scheduling.annotation.Scheduled;
import io.micronaut.websocket.CloseReason;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class InboxMessagesWebSocketMaintenanceJob {
    private final InboxMessagesWebSocketSessionRegistry sessionRegistry;
    private final InboxMessagesWebSocketSerializer serializer;
    private final InboxMessagesWebSocketProperties properties;

    @Scheduled(fixedDelay = "${inbox.websocket.maintenance-interval:1s}")
    void maintainSessions() {
        long now = System.currentTimeMillis();
        for (InboxMessagesWebSocketSessionContext context : sessionRegistry.snapshot()) {
            maintainSession(context, now);
        }
    }

    void maintainSession(InboxMessagesWebSocketSessionContext context, long now) {
        if (!context.getSession().isOpen()) {
            sessionRegistry.remove(context.getSessionId());
            return;
        }
        if (!context.isAuthenticated() && now >= context.getAuthDeadlineAt()) {
            serializer.sendAck(
                context.getSession(),
                serializer.error(null, io.micronaut.http.HttpStatus.REQUEST_TIMEOUT, "AUTH_TIMEOUT", "连接建立后 5 秒内必须完成 authenticate")
            );
            context.getSession().close(CloseReason.POLICY_VIOLATION);
            sessionRegistry.remove(context.getSessionId());
            return;
        }
        if (!context.isAuthenticated()) {
            return;
        }
        if (now - context.getLastActivityAt() >= properties.getIdleTimeout().toMillis()) {
            context.getSession().close(CloseReason.GOING_AWAY);
            sessionRegistry.remove(context.getSessionId());
            return;
        }
        if (now - context.getLastHeartbeatAt() >= properties.getHeartbeatInterval().toMillis()) {
            try {
                context.getSession().sendPingAsync("messages".getBytes(StandardCharsets.UTF_8));
                context.markHeartbeat(now);
            } catch (Exception e) {
                log.debug("websocket heartbeat failed sessionId={} error={}", context.getSessionId(), e.toString());
            }
        }
    }
}
