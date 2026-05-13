package com.xiaoyi.inbox.websocket;

import com.xiaoyi.common.tenant.TenantContextElement;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.repository.UserRepository;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.core.propagation.PropagatedContext;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.token.validator.TokenValidator;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@Singleton
@RequiredArgsConstructor
public class InboxMessagesWebSocketAuthenticationService {
    private static final String SINGLE_TOKEN_REJECT_MESSAGE = "您的账号已在其他设备登录，请重新登录";

    private final List<TokenValidator<HttpRequest<?>>> tokenValidators;
    private final UserRepository userRepository;

    public AuthenticationResult authenticate(InboxMessagesWebSocketProtocol.AuthenticatePayload payload) {
        String token = normalize(payload == null ? null : payload.token());
        if (token == null) {
            throw new InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException(
                HttpStatus.UNAUTHORIZED,
                "AUTHENTICATION_FAILED",
                "token 缺失"
            );
        }

        Authentication authentication = null;
        for (TokenValidator<HttpRequest<?>> tokenValidator : tokenValidators) {
            authentication = Flux.from(tokenValidator.validateToken(token, null)).blockFirst();
            if (authentication != null) {
                break;
            }
        }
        if (authentication == null) {
            throw new InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException(
                HttpStatus.UNAUTHORIZED,
                "AUTHENTICATION_FAILED",
                "token 无效或已过期"
            );
        }

        Map<String, Object> attributes = authentication.getAttributes();
        String tenantId = normalize(asString(attributes.get("tenantId")));
        String operatorId = normalize(authentication.getName());
        String jti = normalize(asString(attributes.get("jti")));
        validateActiveToken(tenantId, operatorId, jti);
        String username = normalize(asString(attributes.get("username")));
        return new AuthenticationResult(tenantId, operatorId, username == null ? operatorId : username, jti);
    }

    public void validateActiveToken(String tenantId, String operatorId, String jti) {
        String normalizedTenantId = normalize(tenantId);
        String normalizedOperatorId = normalize(operatorId);
        String normalizedJti = normalize(jti);
        if (normalizedTenantId == null || normalizedOperatorId == null || normalizedJti == null) {
            throw singleTokenRejected();
        }

        User user = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement(normalizedTenantId))
            .propagate(() -> userRepository.findByIdAndTenantId(normalizedOperatorId, normalizedTenantId)
                .orElseThrow(this::singleTokenRejected));
        String activeTokenId = normalize(user.getActiveTokenId());
        if (activeTokenId == null || !normalizedJti.equals(activeTokenId)) {
            throw singleTokenRejected();
        }
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException singleTokenRejected() {
        return new InboxMessagesWebSocketSerializer.InboxMessagesWebSocketProtocolException(
            HttpStatus.UNAUTHORIZED,
            "AUTHENTICATION_FAILED",
            SINGLE_TOKEN_REJECT_MESSAGE
        );
    }

    public record AuthenticationResult(String tenantId, String operatorId, String username, String jti) {
    }
}
