package com.xiaoyi.auth.service;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.user.entity.User;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.token.jwt.generator.JwtTokenGenerator;
import io.micronaut.security.token.generator.AccessTokenConfiguration;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Singleton
public class JwtService {
    public record TokenGenerationResult(String token, String jti) {}

    private final JwtTokenGenerator tokenGenerator;
    private final AccessTokenConfiguration accessTokenConfiguration;

    public JwtService(JwtTokenGenerator tokenGenerator, AccessTokenConfiguration accessTokenConfiguration) {
        this.tokenGenerator = tokenGenerator;
        this.accessTokenConfiguration = accessTokenConfiguration;
    }

    public TokenGenerationResult generateToken(User user, List<String> permissions) {
        String jti = UlidCreator.getUlid().toString();
        Map<String, Object> claims = Map.of(
            "username", user.getUsername(),
            "roleId", user.getRoleId() != null ? user.getRoleId() : "",
            "tenantId", user.getTenantId(),
            "permissions", permissions == null ? List.of() : permissions,
            "jti", jti
        );
        Authentication authentication = Authentication.build(user.getId(), List.of(), claims);
        Optional<String> token = tokenGenerator.generateToken(authentication, accessTokenConfiguration.getExpiration());
        return new TokenGenerationResult(token.orElseThrow(() -> new IllegalStateException("生成JWT失败")), jti);
    }
}
