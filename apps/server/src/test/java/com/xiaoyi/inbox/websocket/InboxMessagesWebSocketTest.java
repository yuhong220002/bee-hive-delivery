package com.xiaoyi.inbox.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.inbox.config.InboxMessagesWebSocketProperties;
import io.micronaut.http.MediaType;
import io.micronaut.http.HttpStatus;
import io.micronaut.websocket.CloseReason;
import io.micronaut.websocket.WebSocketSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InboxMessagesWebSocketTest {
    private InboxMessagesWebSocketSessionRegistry sessionRegistry;
    private InboxMessagesWebSocketAuthenticationService authenticationService;
    private InboxMessagesWebSocketCommandDispatcher commandDispatcher;
    private InboxMessagesWebSocket webSocket;
    private WebSocketSession session;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        InboxMessagesWebSocketProperties properties = new InboxMessagesWebSocketProperties();
        sessionRegistry = new InboxMessagesWebSocketSessionRegistry(properties);
        authenticationService = Mockito.mock(InboxMessagesWebSocketAuthenticationService.class);
        commandDispatcher = Mockito.mock(InboxMessagesWebSocketCommandDispatcher.class);
        objectMapper = new ObjectMapper();
        webSocket = new InboxMessagesWebSocket(
            sessionRegistry,
            authenticationService,
            commandDispatcher,
            new InboxMessagesWebSocketSerializer(objectMapper)
        );
        session = Mockito.mock(WebSocketSession.class);
        Mockito.when(session.getId()).thenReturn("session-1");
        Mockito.when(session.isOpen()).thenReturn(true);
        webSocket.onOpen(session);
    }

    @Test
    void unauthenticatedConnectionShouldRejectNonAuthenticateCommand() throws Exception {
        webSocket.onMessage(toJson(new InboxMessagesWebSocketProtocol.Command("fetch_conversations", "cmd-1", null, Map.of())), session);

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(session).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> ack = objectMapper.readValue(rawMessageCaptor.getValue(), Map.class);
        assertEquals(HttpStatus.UNAUTHORIZED.getCode(), ack.get("status"));
        assertEquals("AUTH_REQUIRED", ack.get("errorCode"));
        Mockito.verify(session).close(CloseReason.POLICY_VIOLATION);
    }

    @Test
    void authenticateShouldBindTenantAndOperatorToSession() throws Exception {
        Mockito.when(authenticationService.authenticate(Mockito.any()))
            .thenReturn(new InboxMessagesWebSocketAuthenticationService.AuthenticationResult("system", "operator-1", "admin", "jti-1"));

        webSocket.onMessage(
            toJson(new InboxMessagesWebSocketProtocol.Command(
                "authenticate",
                "cmd-auth",
                null,
                Map.of("token", "valid-token")
            )),
            session
        );

        InboxMessagesWebSocketSessionContext context = sessionRegistry.find("session-1").orElseThrow();
        assertTrue(context.isAuthenticated());
        assertEquals("system", context.getTenantId());
        assertEquals("operator-1", context.getOperatorId());
        assertEquals("jti-1", context.getActiveTokenId());

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(session).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> ack = objectMapper.readValue(rawMessageCaptor.getValue(), Map.class);
        assertEquals(HttpStatus.OK.getCode(), ack.get("status"));
    }

    @Test
    void authenticateShouldCloseConnectionWhenAuthenticationFails() throws Exception {
        Mockito.when(authenticationService.authenticate(Mockito.any()))
            .thenThrow(new InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException(
                HttpStatus.UNAUTHORIZED,
                "AUTHENTICATION_FAILED",
                "token 无效或已过期"
            ));

        webSocket.onMessage(
            toJson(new InboxMessagesWebSocketProtocol.Command(
                "authenticate",
                "cmd-auth",
                null,
                Map.of("token", "invalid-token")
            )),
            session
        );

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(session).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> ack = objectMapper.readValue(rawMessageCaptor.getValue(), Map.class);
        assertEquals(HttpStatus.UNAUTHORIZED.getCode(), ack.get("status"));
        assertEquals("AUTHENTICATION_FAILED", ack.get("errorCode"));
        Mockito.verify(session).close(CloseReason.POLICY_VIOLATION);
    }

    @Test
    void duplicateClientCommandIdShouldReplayAckWithoutRedispatchingBusinessCommand() throws Exception {
        Mockito.when(authenticationService.authenticate(Mockito.any()))
            .thenReturn(new InboxMessagesWebSocketAuthenticationService.AuthenticationResult("system", "operator-1", "admin", "jti-1"));
        Mockito.when(commandDispatcher.dispatch(Mockito.any(), Mockito.any()))
            .thenReturn(new InboxMessagesWebSocketProtocol.Ack("cmd-dup", 200, "ok", null, Map.of("value", 1)));

        webSocket.onMessage(
            toJson(new InboxMessagesWebSocketProtocol.Command(
                "authenticate",
                "cmd-auth",
                null,
                Map.of("token", "valid-token")
            )),
            session
        );
        String duplicateCommand = toJson(new InboxMessagesWebSocketProtocol.Command(
            "mark_read",
            "cmd-dup",
            null,
            Map.of("conversationKey", "conversation-1")
        ));

        webSocket.onMessage(duplicateCommand, session);
        webSocket.onMessage(duplicateCommand, session);

        Mockito.verify(authenticationService, Mockito.times(2)).validateActiveToken("system", "operator-1", "jti-1");
        Mockito.verify(commandDispatcher, Mockito.times(1)).dispatch(Mockito.any(), Mockito.any());
        Mockito.verify(session, Mockito.times(3)).sendSync(Mockito.anyString(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
    }

    @Test
    void authenticatedConnectionShouldRejectSupersededTokenBeforeDispatch() throws Exception {
        Mockito.when(authenticationService.authenticate(Mockito.any()))
            .thenReturn(new InboxMessagesWebSocketAuthenticationService.AuthenticationResult("system", "operator-1", "admin", "stale-jti"));
        Mockito.doThrow(new InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException(
            HttpStatus.UNAUTHORIZED,
            "AUTHENTICATION_FAILED",
            "您的账号已在其他设备登录，请重新登录"
        )).when(authenticationService).validateActiveToken("system", "operator-1", "stale-jti");

        webSocket.onMessage(
            toJson(new InboxMessagesWebSocketProtocol.Command(
                "authenticate",
                "cmd-auth",
                null,
                Map.of("token", "valid-token")
            )),
            session
        );

        webSocket.onMessage(
            toJson(new InboxMessagesWebSocketProtocol.Command("fetch_conversations", "cmd-2", null, Map.of())),
            session
        );

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(session, Mockito.times(2)).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> ack = objectMapper.readValue(rawMessageCaptor.getAllValues().get(1), Map.class);
        assertEquals(HttpStatus.UNAUTHORIZED.getCode(), ack.get("status"));
        assertEquals("AUTHENTICATION_FAILED", ack.get("errorCode"));
        Mockito.verify(session).close(CloseReason.POLICY_VIOLATION);
        Mockito.verifyNoInteractions(commandDispatcher);
        assertTrue(sessionRegistry.find("session-1").isEmpty());
    }

    private String toJson(InboxMessagesWebSocketProtocol.Command command) throws Exception {
        return objectMapper.writeValueAsString(command);
    }
}
