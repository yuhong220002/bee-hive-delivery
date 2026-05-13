package com.xiaoyi.auth.service;

import com.xiaoyi.user.entity.User;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.token.generator.AccessTokenConfiguration;
import io.micronaut.security.token.jwt.generator.JwtTokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    @Mock
    JwtTokenGenerator tokenGenerator;

    @Mock
    AccessTokenConfiguration accessTokenConfiguration;

    JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(tokenGenerator, accessTokenConfiguration);
        when(accessTokenConfiguration.getExpiration()).thenReturn(86400);
        when(tokenGenerator.generateToken(any(Authentication.class), anyInt())).thenReturn(Optional.of("mock-token"));
    }

    @Test
    void generateToken_returnsResultWithNonEmptyJti() {
        JwtService.TokenGenerationResult result = jwtService.generateToken(testUser(), List.of("perm:read"));

        assertNotNull(result);
        assertFalse(result.jti().isBlank());
    }

    @Test
    void generateToken_returnsUniqueJtis() {
        JwtService.TokenGenerationResult first = jwtService.generateToken(testUser(), List.of("perm:read"));
        JwtService.TokenGenerationResult second = jwtService.generateToken(testUser(), List.of("perm:read"));

        assertNotEquals(first.jti(), second.jti());
    }

    @Test
    void generateToken_includesJtiInClaims() {
        JwtService.TokenGenerationResult result = jwtService.generateToken(testUser(), List.of("perm:read"));

        ArgumentCaptor<Authentication> authenticationCaptor = ArgumentCaptor.forClass(Authentication.class);
        verify(tokenGenerator).generateToken(authenticationCaptor.capture(), anyInt());

        Authentication authentication = authenticationCaptor.getValue();
        assertNotNull(authentication);
        Map<String, Object> attributes = authentication.getAttributes();
        assertNotNull(attributes);
        assertEquals(result.jti(), attributes.get("jti"));
    }

    private User testUser() {
        User user = new User();
        user.setId("test-user-id");
        user.setUsername("testuser");
        user.setRoleId("admin");
        user.setTenantId("tenant-123");
        return user;
    }
}
