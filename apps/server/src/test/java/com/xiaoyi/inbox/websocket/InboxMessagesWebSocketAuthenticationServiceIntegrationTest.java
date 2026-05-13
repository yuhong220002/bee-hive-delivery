package com.xiaoyi.inbox.websocket;

import com.xiaoyi.common.tenant.TenantContextElement;
import com.xiaoyi.user.repository.UserRepository;
import io.micronaut.core.propagation.PropagatedContext;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@MicronautTest
class InboxMessagesWebSocketAuthenticationServiceIntegrationTest {
    @Inject
    InboxMessagesWebSocketAuthenticationService authenticationService;

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    UserRepository userRepository;

    @Test
    void authenticateShouldBindTenantAndOperatorFromJwt() {
        var result = authenticationService.authenticate(new InboxMessagesWebSocketProtocol.AuthenticatePayload(issueAdminToken()));

        assertEquals("system", result.tenantId());
        assertNotNull(result.operatorId());
        assertEquals("admin", result.username());
        assertNotNull(result.jti());
    }

    @Test
    void authenticateShouldRejectSupersededToken() {
        String token = issueAdminToken();
        var result = decode(token);

        PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement(result.tenantId()))
            .propagate(() -> {
                var user = userRepository.findByIdAndTenantId(result.operatorId(), result.tenantId()).orElseThrow();
                user.setActiveTokenId("superseded-jti");
                userRepository.update(user);
                return null;
            });

        assertThrows(
            InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException.class,
            () -> authenticationService.authenticate(new InboxMessagesWebSocketProtocol.AuthenticatePayload(token))
        );
    }

    @Test
    void authenticateShouldRejectInvalidToken() {
        assertThrows(
            InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException.class,
            () -> authenticationService.authenticate(new InboxMessagesWebSocketProtocol.AuthenticatePayload("invalid-token"))
        );
    }

    @Test
    void authenticateShouldRejectMissingToken() {
        assertThrows(
            InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException.class,
            () -> authenticationService.authenticate(new InboxMessagesWebSocketProtocol.AuthenticatePayload(null))
        );
    }

    private String issueAdminToken() {
        HttpResponse<Map> response = client.toBlocking().exchange(
            HttpRequest.POST("/api/admin/v1/auth/login", Map.of("username", "admin", "password", "admin123")),
            Map.class
        );
        Map<?, ?> body = response.body();
        Map<?, ?> data = (Map<?, ?>) body.get("data");
        return String.valueOf(data.get("token"));
    }

    private InboxMessagesWebSocketAuthenticationService.AuthenticationResult decode(String token) {
        return authenticationService.authenticate(new InboxMessagesWebSocketProtocol.AuthenticatePayload(token));
    }
}
