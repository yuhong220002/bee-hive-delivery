package com.xiaoyi.inbox.websocket;

import io.micronaut.http.HttpStatus;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.websocket.CloseReason;
import io.micronaut.websocket.WebSocketSession;
import io.micronaut.websocket.annotation.OnClose;
import io.micronaut.websocket.annotation.OnMessage;
import io.micronaut.websocket.annotation.OnOpen;
import io.micronaut.websocket.annotation.ServerWebSocket;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
@ServerWebSocket("/api/messages")
@Secured(SecurityRule.IS_ANONYMOUS)
@RequiredArgsConstructor
public class InboxMessagesWebSocket {
    private final InboxMessagesWebSocketSessionRegistry sessionRegistry;
    private final InboxMessagesWebSocketAuthenticationService authenticationService;
    private final InboxMessagesWebSocketCommandDispatcher commandDispatcher;
    private final InboxMessagesWebSocketSerializer serializer;

    @OnOpen
    public void onOpen(WebSocketSession session) {
        sessionRegistry.register(session);
    }

    @OnClose
    public void onClose(WebSocketSession session) {
        sessionRegistry.remove(session.getId());
    }

    @OnMessage
    @ExecuteOn(TaskExecutors.BLOCKING)
    public void onMessage(String rawMessage, WebSocketSession session) {
        sessionRegistry.touch(session.getId());
        InboxMessagesWebSocketProtocol.Command command;
        try {
            command = serializer.deserializeCommand(rawMessage);
        } catch (InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException e) {
            serializer.sendAck(session, serializer.error(null, e.getStatus(), e.getErrorCode(), e.getMessage()));
            return;
        }

        if ("authenticate".equals(command.type())) {
            handleAuthenticate(command, session);
            return;
        }

        InboxMessagesWebSocketSessionContext context = sessionRegistry.find(session.getId()).orElse(null);
        if (context == null || !context.isAuthenticated()) {
            serializer.sendAck(session, serializer.error(command.clientCommandId(), HttpStatus.UNAUTHORIZED, "AUTH_REQUIRED", "未认证连接只允许发送 authenticate"));
            session.close(CloseReason.POLICY_VIOLATION);
            sessionRegistry.remove(session.getId());
            return;
        }

        try {
            authenticationService.validateActiveToken(context.getTenantId(), context.getOperatorId(), context.getActiveTokenId());
        } catch (InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException e) {
            serializer.sendAck(session, serializer.error(command.clientCommandId(), e.getStatus(), e.getErrorCode(), e.getMessage()));
            session.close(CloseReason.POLICY_VIOLATION);
            sessionRegistry.remove(session.getId());
            return;
        }

        var replayedAck = context.findAcknowledgedCommand(command.clientCommandId());
        if (replayedAck.isPresent()) {
            serializer.sendAck(session, replayedAck.get());
            return;
        }

        try {
            InboxMessagesWebSocketProtocol.Ack ack = commandDispatcher.dispatch(context, command);
            context.rememberAcknowledgedCommand(command.clientCommandId(), ack);
            serializer.sendAck(session, ack);
        } catch (InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException e) {
            InboxMessagesWebSocketProtocol.Ack ack = serializer.error(command.clientCommandId(), e.getStatus(), e.getErrorCode(), e.getMessage());
            context.rememberAcknowledgedCommand(command.clientCommandId(), ack);
            serializer.sendAck(session, ack);
        } catch (Exception e) {
            log.warn("messages websocket command failed type={} sessionId={} error={}", command.type(), session.getId(), e.toString());
            InboxMessagesWebSocketProtocol.Ack ack = serializer.error(command.clientCommandId(), HttpStatus.INTERNAL_SERVER_ERROR, "COMMAND_FAILED", "命令执行失败");
            context.rememberAcknowledgedCommand(command.clientCommandId(), ack);
            serializer.sendAck(session, ack);
        }
    }

    private void handleAuthenticate(InboxMessagesWebSocketProtocol.Command command, WebSocketSession session) {
        InboxMessagesWebSocketSessionContext context = sessionRegistry.find(session.getId()).orElse(null);
        if (context == null) {
            sessionRegistry.register(session);
            context = sessionRegistry.find(session.getId()).orElseThrow();
        }
        if (context.isAuthenticated()) {
            serializer.sendAck(session, serializer.error(command.clientCommandId(), HttpStatus.CONFLICT, "ALREADY_AUTHENTICATED", "当前连接已完成认证"));
            return;
        }
        try {
            InboxMessagesWebSocketAuthenticationService.AuthenticationResult result = authenticationService.authenticate(
                serializer.convertPayload(command.payload(), InboxMessagesWebSocketProtocol.AuthenticatePayload.class)
            );
            sessionRegistry.authenticate(session.getId(), result.tenantId(), result.operatorId(), result.username(), result.jti());
            serializer.sendAck(
                session,
                serializer.success(
                    command.clientCommandId(),
                    "认证成功",
                    new InboxMessagesWebSocketProtocol.AuthenticateAckPayload(
                        new InboxMessagesWebSocketProtocol.UserPayload(result.operatorId(), result.username(), result.tenantId())
                    )
                )
            );
        } catch (InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException e) {
            serializer.sendAck(session, serializer.error(command.clientCommandId(), e.getStatus(), e.getErrorCode(), e.getMessage()));
            session.close(CloseReason.POLICY_VIOLATION);
            sessionRegistry.remove(session.getId());
        }
    }
}
