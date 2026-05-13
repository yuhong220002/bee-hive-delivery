package com.xiaoyi.common.filter;

import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextElement;
import com.xiaoyi.tenant.service.TenantAccessService;
import io.micronaut.core.propagation.PropagatedContext;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantImpersonationFilterTest {

    @Mock
    private SecurityService securityService;
    @Mock
    private TenantAccessService tenantAccessService;
    @Mock
    private AuditService auditService;

    @Test
    void rejectsMissingTenantClaim() {
        TenantImpersonationFilter filter = new TenantImpersonationFilter(securityService, tenantAccessService, auditService);
        HttpRequest<?> request = mock(HttpRequest.class);
        ServerFilterChain chain = mock(ServerFilterChain.class);

        Authentication authentication = Authentication.build("user-1", List.of(), Map.of());
        when(securityService.getAuthentication()).thenReturn(Optional.of(authentication));

        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement("tenant-a"));
        try (PropagatedContext.Scope ignored = context.propagate()) {
            HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
            assertEquals(HttpStatus.UNAUTHORIZED, response.getStatus());
        }
    }

    @Test
    void rejectsBlankTenantClaim() {
        TenantImpersonationFilter filter = new TenantImpersonationFilter(securityService, tenantAccessService, auditService);
        HttpRequest<?> request = mock(HttpRequest.class);
        ServerFilterChain chain = mock(ServerFilterChain.class);

        Authentication authentication = Authentication.build("user-1", List.of(), Map.of("tenantId", " "));
        when(securityService.getAuthentication()).thenReturn(Optional.of(authentication));

        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement("tenant-a"));
        try (PropagatedContext.Scope ignored = context.propagate()) {
            HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
            assertNotNull(response);
            assertEquals(HttpStatus.UNAUTHORIZED, response.getStatus());
        }
    }

    @Test
    void blocksCrossTenantForNonSuperAdmin() {
        TenantImpersonationFilter filter = new TenantImpersonationFilter(securityService, tenantAccessService, auditService);
        HttpRequest<?> request = mock(HttpRequest.class);
        ServerFilterChain chain = mock(ServerFilterChain.class);

        Authentication authentication = Authentication.build("user-1", List.of(), Map.of("tenantId", "tenant-a"));
        when(securityService.getAuthentication()).thenReturn(Optional.of(authentication));
        when(tenantAccessService.isSuperAdmin("user-1", "tenant-a")).thenReturn(false);

        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement("tenant-b"));
        try (PropagatedContext.Scope ignored = context.propagate()) {
            HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
            assertNotNull(response);
            assertEquals(HttpStatus.FORBIDDEN, response.getStatus());
        }
    }

    @Test
    void allowsCrossTenantForSuperAdminAndAudits() {
        TenantImpersonationFilter filter = new TenantImpersonationFilter(securityService, tenantAccessService, auditService);
        HttpRequest<?> request = HttpRequest.GET("/api/test");
        ServerFilterChain chain = req -> Mono.just(HttpResponse.ok());

        Authentication authentication = Authentication.build("user-2", List.of(), Map.of("tenantId", "system"));
        when(securityService.getAuthentication()).thenReturn(Optional.of(authentication));
        when(tenantAccessService.isSuperAdmin("user-2", "system")).thenReturn(true);

        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement("tenant-c"));
        try (PropagatedContext.Scope ignored = context.propagate()) {
            HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
            assertNotNull(response);
            assertEquals(HttpStatus.OK, response.getStatus());
        }
        verify(auditService).record(
            eq("user-2"),
            eq("user"),
            eq(com.xiaoyi.audit.enums.AuditAction.TENANT_IMPERSONATE),
            eq("tenant"),
            eq("tenant-c"),
            eq("success"),
            eq("operatorTenantId=system; path=/api/test"),
            anyString()
        );
    }
}
