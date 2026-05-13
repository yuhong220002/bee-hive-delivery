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

class InboxMessagesWebSocketMaintenanceJobTest {
    private InboxMessagesWebSocketSessionRegistry sessionRegistry;
    private InboxMessagesWebSocketMaintenanceJob maintenanceJob;
    private WebSocketSession session;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        InboxMessagesWebSocketProperties properties = new InboxMessagesWebSocketProperties();
        sessionRegistry = new InboxMessagesWebSocketSessionRegistry(properties);
        objectMapper = new ObjectMapper();
        maintenanceJob = new InboxMessagesWebSocketMaintenanceJob(
            sessionRegistry,
            new InboxMessagesWebSocketSerializer(objectMapper),
            properties
        );
        session = Mockito.mock(WebSocketSession.class);
        Mockito.when(session.getId()).thenReturn("session-timeout");
        Mockito.when(session.isOpen()).thenReturn(true);
    }

    @Test
    void shouldRejectAuthenticationTimeoutDeterministically() throws Exception {
        InboxMessagesWebSocketSessionContext context = sessionRegistry.register(session);
        context.setAuthDeadlineAt(System.currentTimeMillis() - 1);

        maintenanceJob.maintainSession(context, System.currentTimeMillis());

        ArgumentCaptor<String> rawMessageCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(session).sendSync(rawMessageCaptor.capture(), Mockito.eq(MediaType.TEXT_PLAIN_TYPE));
        Map<?, ?> ack = objectMapper.readValue(rawMessageCaptor.getValue(), Map.class);
        assertEquals(HttpStatus.REQUEST_TIMEOUT.getCode(), ack.get("status"));
        assertEquals("AUTH_TIMEOUT", ack.get("errorCode"));
        Mockito.verify(session).close(CloseReason.POLICY_VIOLATION);
        assertEquals(true, sessionRegistry.find("session-timeout").isEmpty());
    }
}
