package com.xiaoyi.common.filter;

import com.xiaoyi.common.tenant.DefaultTenantContextAccessor;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.tenant.entity.Tenant;
import com.xiaoyi.tenant.enums.TenantStatus;
import com.xiaoyi.tenant.repository.TenantRepository;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.filter.ServerFilterChain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantStatusFilterTest {

    @Mock
    private TenantRepository tenantRepository;

    @Test
    void allowsSystemTenant() {
        TenantStatusFilter filter = new TenantStatusFilter(tenantRepository, new DefaultTenantContextAccessor());
        HttpRequest<?> request = HttpRequest.GET("/api/test")
            .header(TenantConstants.TENANT_HEADER, TenantConstants.SYSTEM_TENANT_ID);
        ServerFilterChain chain = mock(ServerFilterChain.class);
        when(chain.proceed(request)).thenReturn(Mono.just(HttpResponse.ok()));

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertEquals(HttpStatus.OK, response.getStatus());
    }

    @Test
    void blocksMissingTenant() {
        TenantStatusFilter filter = new TenantStatusFilter(tenantRepository, new DefaultTenantContextAccessor());
        String tenantId = "tenant-x";
        HttpRequest<?> request = HttpRequest.GET("/api/test")
            .header(TenantConstants.TENANT_HEADER, tenantId);
        ServerFilterChain chain = mock(ServerFilterChain.class);
        when(tenantRepository.findByTenantId(tenantId)).thenReturn(Optional.empty());

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
        verify(tenantRepository).findByTenantId(tenantId);
    }

    @Test
    void blocksSuspendedTenant() {
        TenantStatusFilter filter = new TenantStatusFilter(tenantRepository, new DefaultTenantContextAccessor());
        String tenantId = "tenant-s";
        HttpRequest<?> request = HttpRequest.GET("/api/test")
            .header(TenantConstants.TENANT_HEADER, tenantId);
        ServerFilterChain chain = mock(ServerFilterChain.class);
        Tenant tenant = new Tenant();
        tenant.setStatus(TenantStatus.SUSPENDED);
        when(tenantRepository.findByTenantId(tenantId)).thenReturn(Optional.of(tenant));

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertEquals(HttpStatus.FORBIDDEN, response.getStatus());
    }

    @Test
    void allowsActiveTenant() {
        TenantStatusFilter filter = new TenantStatusFilter(tenantRepository, new DefaultTenantContextAccessor());
        String tenantId = "tenant-a";
        HttpRequest<?> request = HttpRequest.GET("/api/test")
            .header(TenantConstants.TENANT_HEADER, tenantId);
        ServerFilterChain chain = mock(ServerFilterChain.class);
        when(chain.proceed(request)).thenReturn(Mono.just(HttpResponse.ok()));
        Tenant tenant = new Tenant();
        tenant.setStatus(TenantStatus.ACTIVE);
        when(tenantRepository.findByTenantId(tenantId)).thenReturn(Optional.of(tenant));

        HttpResponse<?> response = Mono.from(filter.doFilter(request, chain)).block();
        assertEquals(HttpStatus.OK, response.getStatus());
    }
}
