package com.xiaoyi.common.filter;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantContextUtils;
import com.xiaoyi.tenant.service.TenantAccessService;
import io.micronaut.core.order.Ordered;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Filter;
import io.micronaut.http.filter.HttpServerFilter;
import io.micronaut.http.filter.ServerFilterChain;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.utils.SecurityService;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

@Filter("/api/**")
public class TenantImpersonationFilter implements HttpServerFilter, Ordered {
    private static final List<String> PATH_WHITELIST_PREFIXES = List.of(
        "/api/admin/v1/auth/login"
    );

    private final SecurityService securityService;
    private final TenantAccessService tenantAccessService;
    private final AuditService auditService;

    public TenantImpersonationFilter(SecurityService securityService,
                                     TenantAccessService tenantAccessService,
                                     AuditService auditService) {
        this.securityService = securityService;
        this.tenantAccessService = tenantAccessService;
        this.auditService = auditService;
    }

    @Override
    public int getOrder() {
        return 200;
    }

    @Override
    public Publisher<MutableHttpResponse<?>> doFilter(HttpRequest<?> request, ServerFilterChain chain) {
        if (isWhitelisted(request.getPath())) {
            return chain.proceed(request);
        }

        return Mono.fromCallable(securityService::getAuthentication)
            .flatMapMany(authOpt -> handleWithAuthentication(authOpt, request, chain));
    }

    private Publisher<MutableHttpResponse<?>> handleWithAuthentication(Optional<Authentication> authOpt,
                                                                       HttpRequest<?> request,
                                                                       ServerFilterChain chain) {
        if (authOpt.isEmpty()) {
            return chain.proceed(request);
        }

        Authentication authentication = authOpt.get();
        String targetTenantId = TenantContextUtils.resolveTenantIdOrSystem();
        String authTenantId = resolveAuthTenantId(authentication);
        if (authTenantId == null || authTenantId.isBlank()) {
            return Flux.just(unauthorizedResponse());
        }
        if (authTenantId != null && !authTenantId.isBlank() && !authTenantId.equals(targetTenantId)) {
            String userId = authentication.getName();
            if (!tenantAccessService.isSuperAdmin(userId, authTenantId)) {
                return Flux.just(forbiddenResponse());
            }
            auditService.record(
                userId,
                "user",
                AuditAction.TENANT_IMPERSONATE,
                "tenant",
                targetTenantId,
                "success",
                "operatorTenantId=" + authTenantId + "; path=" + request.getPath(),
                resolveRequestId(request)
            );
        }

        return chain.proceed(request);
    }

    private String resolveAuthTenantId(Authentication authentication) {
        Object tenantClaim = authentication.getAttributes().get("tenantId");
        if (tenantClaim == null) {
            return null;
        }
        return tenantClaim.toString();
    }

    private MutableHttpResponse<ApiResponse<Void>> forbiddenResponse() {
        return HttpResponse.status(HttpStatus.FORBIDDEN)
            .body(ApiResponse.error(403, "无权限跨租户操作"));
    }

    private MutableHttpResponse<ApiResponse<Void>> unauthorizedResponse() {
        return HttpResponse.status(HttpStatus.UNAUTHORIZED)
            .body(ApiResponse.error(401, "tenantId缺失"));
    }

    private String resolveRequestId(HttpRequest<?> request) {
        String requestId = request.getHeaders().get("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            return UlidCreator.getUlid().toString();
        }
        return requestId.trim();
    }

    private boolean isWhitelisted(String path) {
        if (path == null) {
            return false;
        }
        for (String prefix : PATH_WHITELIST_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
