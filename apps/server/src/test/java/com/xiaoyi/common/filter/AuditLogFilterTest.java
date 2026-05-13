package com.xiaoyi.common.filter;

import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.filter.ServerFilterChain;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.utils.SecurityService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogFilterTest {

    @Mock
    SecurityService securityService;

    @Mock
    AuditService auditService;

    @Test
    void recordsRequestIdOnSuccess() {
        AuditLogFilter filter = new AuditLogFilter(securityService, auditService);
        HttpRequest<?> request = HttpRequest.POST("/api/test", Map.of())
            .header("X-Request-Id", "req-1");
        ServerFilterChain chain = req -> Mono.just(HttpResponse.ok());

        Authentication authentication = Authentication.build("user-1", List.of(), Map.of("tenantId", "tenant-a"));
        when(securityService.getAuthentication()).thenReturn(Optional.of(authentication));

        Mono.from(filter.doFilter(request, chain)).block();

        verify(auditService).record(
            eq("user-1"),
            eq("user"),
            eq(AuditAction.CREATE),
            eq("test"),
            eq(null),
            eq("success"),
            eq(null),
            eq("req-1")
        );
    }

    @Test
    void recordsFailureWithRequestId() {
        AuditLogFilter filter = new AuditLogFilter(securityService, auditService);
        HttpRequest<?> request = HttpRequest.GET("/api/test")
            .header("X-Request-Id", "req-2");
        ServerFilterChain chain = req -> Mono.error(new IllegalStateException("boom"));

        Authentication authentication = Authentication.build("user-2", List.of(), Map.of("tenantId", "tenant-a"));
        when(securityService.getAuthentication()).thenReturn(Optional.of(authentication));

        Mono.from(filter.doFilter(request, chain)).onErrorResume(e -> Mono.just(HttpResponse.serverError())).block();

        verify(auditService).record(
            eq("user-2"),
            eq("user"),
            eq(AuditAction.UPDATE),
            eq("test"),
            eq(null),
            eq("fail"),
            anyString(),
            eq("req-2")
        );
    }

    @Test
    void resolvesTargetTypeForAdminApi() {
        AuditLogFilter filter = new AuditLogFilter(securityService, auditService);
        HttpRequest<?> request = HttpRequest.PUT("/api/admin/v1/roles/role-1", Map.of())
            .header("X-Request-Id", "req-3");
        ServerFilterChain chain = req -> Mono.just(HttpResponse.ok());

        Authentication authentication = Authentication.build("user-3", List.of(), Map.of("tenantId", "tenant-a"));
        when(securityService.getAuthentication()).thenReturn(Optional.of(authentication));

        Mono.from(filter.doFilter(request, chain)).block();

        verify(auditService).record(
            eq("user-3"),
            eq("user"),
            eq(AuditAction.UPDATE),
            eq("roles"),
            eq(null),
            eq("success"),
            eq(null),
            eq("req-3")
        );
    }
}
