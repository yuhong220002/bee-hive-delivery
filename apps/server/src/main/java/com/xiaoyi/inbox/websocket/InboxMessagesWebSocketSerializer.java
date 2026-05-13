package com.xiaoyi.inbox.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micronaut.http.MediaType;
import io.micronaut.http.HttpStatus;
import io.micronaut.websocket.WebSocketSession;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@Singleton
@RequiredArgsConstructor
public class InboxMessagesWebSocketSerializer {
    private final ObjectMapper objectMapper;

    public InboxMessagesWebSocketProtocol.Command deserializeCommand(String rawMessage) {
        try {
            InboxMessagesWebSocketProtocol.Command command = objectMapper.readValue(rawMessage, InboxMessagesWebSocketProtocol.Command.class);
            if (command == null || command.type() == null || command.type().isBlank()) {
                throw new InboxMessagesWebSocketProtocolException(HttpStatus.BAD_REQUEST, "INVALID_COMMAND", "命令类型不能为空");
            }
            return new InboxMessagesWebSocketProtocol.Command(
                command.type().trim(),
                command.clientCommandId(),
                command.timestamp(),
                command.payload() == null ? Map.of() : command.payload()
            );
        } catch (JsonProcessingException e) {
            throw new InboxMessagesWebSocketProtocolException(HttpStatus.BAD_REQUEST, "INVALID_COMMAND", "命令格式错误", e);
        }
    }

    public <T> T convertPayload(Map<String, Object> payload, Class<T> payloadType) {
        try {
            return objectMapper.convertValue(payload == null ? Map.of() : payload, payloadType);
        } catch (IllegalArgumentException e) {
            throw new InboxMessagesWebSocketProtocolException(HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "命令载荷不合法", e);
        }
    }

    public InboxMessagesWebSocketProtocol.Ack success(String clientCommandId, String message, Object payload) {
        return new InboxMessagesWebSocketProtocol.Ack(clientCommandId, HttpStatus.OK.getCode(), message, null, payload);
    }

    public InboxMessagesWebSocketProtocol.Ack error(String clientCommandId, HttpStatus status, String errorCode, String message) {
        return new InboxMessagesWebSocketProtocol.Ack(clientCommandId, status.getCode(), message, errorCode, null);
    }

    public String serializeAck(InboxMessagesWebSocketProtocol.Ack ack) {
        try {
            return objectMapper.writeValueAsString(ack);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("WebSocket Ack 序列化失败", e);
        }
    }

    public String serializeEvent(InboxMessagesWebSocketProtocol.Event event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("WebSocket Event 序列化失败", e);
        }
    }

    public void sendAck(WebSocketSession session, InboxMessagesWebSocketProtocol.Ack ack) {
        session.sendSync(serializeAck(ack), MediaType.TEXT_PLAIN_TYPE);
    }

    public void sendEvent(WebSocketSession session, InboxMessagesWebSocketProtocol.Event event) {
        session.sendSync(serializeEvent(event), MediaType.TEXT_PLAIN_TYPE);
    }

    public static final class InboxMessagesWebSocketProtocolException extends RuntimeException {
        private final HttpStatus status;
        private final String errorCode;

        public InboxMessagesWebSocketProtocolException(HttpStatus status, String errorCode, String message) {
            super(message);
            this.status = status;
            this.errorCode = errorCode;
        }

        public InboxMessagesWebSocketProtocolException(HttpStatus status, String errorCode, String message, Throwable cause) {
            super(message, cause);
            this.status = status;
            this.errorCode = errorCode;
        }

        public HttpStatus getStatus() {
            return status;
        }

        public String getErrorCode() {
            return errorCode;
        }
    }
}
