package com.xiaoyi.common.filter;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.repository.UserRepository;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpRequest;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.filter.ServerFilterChain;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.filters.SecurityFilter;
import io.micronaut.http.filter.ServerFilterPhase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActiveTokenValidationFilterTest {

    private UserRepository userRepository;
    private ActiveTokenValidationFilter filter;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        filter = new ActiveTokenValidationFilter(userRepository);
    }

    @Test
    void order_runsAfterSecurityFilter() {
        assertEquals(ServerFilterPhase.SECURITY.after(), filter.getOrder());
    }

    @Test
    void noAuthentication_passesThrough() {
        HttpRequest<?> request = HttpRequest.GET("/api/v1/test");
        ServerFilterChain chain = mock(ServerFilterChain.class);
        when(chain.proceed(any())).thenReturn(Flux.just(HttpResponse.ok()));

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatus());
        verify(chain).proceed(request);
    }

    @Test
    void noJti_returns40101() {
        Authentication auth = mock(Authentication.class);
        when(auth.getAttributes()).thenReturn(Map.of());
        MutableHttpRequest<?> request = HttpRequest.GET("/api/v1/test");
        request.setAttribute(SecurityFilter.AUTHENTICATION, auth);
        ServerFilterChain chain = mock(ServerFilterChain.class);

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();

        assertNotNull(response);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatus());
        ApiResponse<?> body = (ApiResponse<?>) response.body();
        assertNotNull(body);
        assertEquals(40101, body.getCode());
        verify(chain, never()).proceed(any());
    }

    @Test
    void jtiMatches_passesThrough() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("user-1");
        when(auth.getAttributes()).thenReturn(Map.of("jti", "token-abc", "tenantId", "tenant-1"));

        User user = new User();
        user.setActiveTokenId("token-abc");
        when(userRepository.findByIdAndTenantId("user-1", "tenant-1")).thenReturn(Optional.of(user));

        MutableHttpRequest<?> request = HttpRequest.GET("/api/v1/test");
        request.setAttribute(SecurityFilter.AUTHENTICATION, auth);
        ServerFilterChain chain = mock(ServerFilterChain.class);
        when(chain.proceed(any())).thenReturn(Flux.just(HttpResponse.ok()));

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();

        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatus());
        verify(chain).proceed(request);
    }

    @Test
    void jtiMismatch_returns40101() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("user-1");
        when(auth.getAttributes()).thenReturn(Map.of("jti", "token-old", "tenantId", "tenant-1"));

        User user = new User();
        user.setActiveTokenId("token-new");
        when(userRepository.findByIdAndTenantId("user-1", "tenant-1")).thenReturn(Optional.of(user));

        MutableHttpRequest<?> request = HttpRequest.GET("/api/v1/test");
        request.setAttribute(SecurityFilter.AUTHENTICATION, auth);
        ServerFilterChain chain = mock(ServerFilterChain.class);

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();

        assertNotNull(response);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatus());
        ApiResponse<?> body = (ApiResponse<?>) response.body();
        assertNotNull(body);
        assertEquals(40101, body.getCode());
        verify(chain, never()).proceed(any());
    }

    @Test
    void userNotFound_returns40101() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("user-1");
        when(auth.getAttributes()).thenReturn(Map.of("jti", "token-abc", "tenantId", "tenant-1"));
        when(userRepository.findByIdAndTenantId("user-1", "tenant-1")).thenReturn(Optional.empty());

        MutableHttpRequest<?> request = HttpRequest.GET("/api/v1/test");
        request.setAttribute(SecurityFilter.AUTHENTICATION, auth);
        ServerFilterChain chain = mock(ServerFilterChain.class);

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();

        assertNotNull(response);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatus());
        ApiResponse<?> body = (ApiResponse<?>) response.body();
        assertNotNull(body);
        assertEquals(40101, body.getCode());
        verify(chain, never()).proceed(any());
    }

    @Test
    void activeTokenIdNull_returns40101() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("user-1");
        when(auth.getAttributes()).thenReturn(Map.of("jti", "token-abc", "tenantId", "tenant-1"));

        User user = new User();
        user.setActiveTokenId(null);
        when(userRepository.findByIdAndTenantId("user-1", "tenant-1")).thenReturn(Optional.of(user));

        MutableHttpRequest<?> request = HttpRequest.GET("/api/v1/test");
        request.setAttribute(SecurityFilter.AUTHENTICATION, auth);
        ServerFilterChain chain = mock(ServerFilterChain.class);

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();

        assertNotNull(response);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatus());
        ApiResponse<?> body = (ApiResponse<?>) response.body();
        assertNotNull(body);
        assertEquals(40101, body.getCode());
        verify(chain, never()).proceed(any());
    }
}
