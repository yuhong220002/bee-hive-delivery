package com.xiaoyi.auth.controller;

import com.xiaoyi.auth.service.JwtService;
import com.xiaoyi.auth.service.UserPermissionService;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.service.UserService;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.utils.SecurityService;
import io.micronaut.test.annotation.MockBean;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@MicronautTest
class AdminAuthControllerTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    AdminAuthController controller;

    @Inject
    UserService userService;

    @Inject
    JwtService jwtService;

    @Inject
    UserPermissionService userPermissionService;

    @Inject
    SecurityService securityService;

    @BeforeEach
    void setUp() {
        when(userService.findByUsername("admin")).thenReturn(Optional.of(testUser()));
        when(userService.checkPassword("admin123", "admin123")).thenReturn(true);
        when(userPermissionService.resolvePermissions(any(User.class))).thenReturn(List.of("perm:read"));
        JwtService.TokenGenerationResult mockResult = new JwtService.TokenGenerationResult("mock-token", "mock-jti-123");
        when(jwtService.generateToken(any(User.class), anyList())).thenReturn(mockResult);
    }

    @Test
    void adminLoginReturnsToken() {
        Map<String, String> payload = Map.of(
            "username", "admin",
            "password", "admin123"
        );
        HttpResponse<Map> response = client.toBlocking()
            .exchange(HttpRequest.POST("/api/admin/v1/auth/login", payload), Map.class);

        assertEquals(200, response.code());
        Map<?, ?> body = response.body();
        assertNotNull(body);
        assertEquals(0, body.get("code"));

        Map<?, ?> data = (Map<?, ?>) body.get("data");
        assertNotNull(data);
        assertNotNull(data.get("token"));
        assertNotNull(data.get("user"));
    }

    @Test
    void login_success_storesJti() {
        Map<String, String> payload = Map.of(
            "username", "admin",
            "password", "admin123"
        );

        client.toBlocking().exchange(HttpRequest.POST("/api/admin/v1/auth/login", payload), Map.class);

        verify(userService).updateActiveTokenId(eq("user-1"), eq("tenant-a"), eq("mock-jti-123"));
    }

    @Test
    void logout_clearsActiveTokenId() {
        when(securityService.getAuthentication()).thenReturn(Optional.of(
            Authentication.build("user-1", List.of(), Map.of("tenantId", "tenant-a"))
        ));

        assertDoesNotThrow(() -> controller.logout());

        verify(userService).updateActiveTokenId(eq("user-1"), eq("tenant-a"), eq(null));
    }

    @MockBean(UserService.class)
    UserService userService() {
        return mock(UserService.class);
    }

    @MockBean(JwtService.class)
    JwtService jwtService() {
        return mock(JwtService.class);
    }

    @MockBean(UserPermissionService.class)
    UserPermissionService userPermissionService() {
        return mock(UserPermissionService.class);
    }

    @MockBean(SecurityService.class)
    SecurityService securityService() {
        return mock(SecurityService.class);
    }

    private User testUser() {
        User user = new User();
        user.setId("user-1");
        user.setTenantId("tenant-a");
        user.setUsername("admin");
        user.setPassword("admin123");
        user.setNickname("Admin");
        user.setRoleId("super_admin");
        user.setEnabled(true);
        return user;
    }
}
