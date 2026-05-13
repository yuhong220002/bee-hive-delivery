package com.xiaoyi.common.filter;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.filter.ServerFilterChain;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TenantHeaderFilterTest {

    @Test
    void rejectsMissingTenantOnNonWhitelistedPath() {
        TenantHeaderFilter filter = new TenantHeaderFilter(new SimpleMeterRegistry());
        HttpRequest<?> request = HttpRequest.GET("/api/v1/users");
        ServerFilterChain chain = httpRequest -> Flux.just(HttpResponse.ok());

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
        ApiResponse<?> body = (ApiResponse<?>) response.body();
        assertNotNull(body);
        assertEquals(400, body.getCode());
    }

    @Test
    void allowsWhitelistedPathWithoutTenantHeader() {
        TenantHeaderFilter filter = new TenantHeaderFilter(new SimpleMeterRegistry());
        HttpRequest<?> request = HttpRequest.GET("/health");
        ServerFilterChain chain = httpRequest -> Flux.just(HttpResponse.ok());

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatus());
    }

    @Test
    void allowsWhitelistedPathWithInvalidTenantHeader() {
        TenantHeaderFilter filter = new TenantHeaderFilter(new SimpleMeterRegistry());
        HttpRequest<?> request = HttpRequest.GET("/health")
            .header(TenantConstants.TENANT_HEADER, "invalid-tenant");
        ServerFilterChain chain = httpRequest -> Flux.just(HttpResponse.ok());

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatus());
    }

    @Test
    void allowsLoginWithoutTenantHeader() {
        TenantHeaderFilter filter = new TenantHeaderFilter(new SimpleMeterRegistry());
        HttpRequest<?> request = HttpRequest.POST("/api/admin/v1/auth/login", "body");
        ServerFilterChain chain = httpRequest -> Flux.just(HttpResponse.ok());

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatus());
    }

    @Test
    void allowsCallbackWithoutTenantHeader() {
        TenantHeaderFilter filter = new TenantHeaderFilter(new SimpleMeterRegistry());
        HttpRequest<?> request = HttpRequest.POST("/chatly/callback/message", "body");
        ServerFilterChain chain = httpRequest -> Flux.just(HttpResponse.ok());

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatus());
    }

    @Test
    void allowsWebSocketHandshakePathWithoutTenantHeader() {
        TenantHeaderFilter filter = new TenantHeaderFilter(new SimpleMeterRegistry());
        HttpRequest<?> request = HttpRequest.GET("/api/messages")
            .header("Connection", "Upgrade")
            .header("Upgrade", "websocket");
        ServerFilterChain chain = httpRequest -> Flux.just(HttpResponse.ok());

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatus());
    }

    @Test
    void acceptsTenantHeader() {
        TenantHeaderFilter filter = new TenantHeaderFilter(new SimpleMeterRegistry());
        HttpRequest<?> request = HttpRequest.GET("/api/v1/users")
            .header(TenantConstants.TENANT_HEADER, "tenant-x");
        ServerFilterChain chain = httpRequest -> Flux.just(HttpResponse.ok());

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatus());
    }
}
