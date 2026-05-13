package com.xiaoyi.common.filter;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.core.order.Ordered;
import io.micronaut.http.HttpMethod;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Filter;
import io.micronaut.http.filter.HttpServerFilter;
import io.micronaut.http.filter.ServerFilterChain;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.utils.SecurityService;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Optional;

@Filter("/**")
@ExecuteOn(TaskExecutors.BLOCKING)
public class AuditLogFilter implements HttpServerFilter, Ordered {
    private static final List<String> PATH_WHITELIST_PREFIXES = List.of(
        "/api/admin/v1/auth/login"
    );

    private final SecurityService securityService;
    private final AuditService auditService;

    public AuditLogFilter(SecurityService securityService, AuditService auditService) {
        this.securityService = securityService;
        this.auditService = auditService;
    }

    @Override
    public int getOrder() {
        return 300;
    }

    @Override
    public Publisher<MutableHttpResponse<?>> doFilter(HttpRequest<?> request, ServerFilterChain chain) {
        if (isWhitelisted(request.getPath())) {
            return chain.proceed(request);
        }

        Optional<Authentication> authOpt = securityService.getAuthentication();
        if (authOpt.isEmpty()) {
            return chain.proceed(request);
        }
        Authentication authentication = authOpt.get();
        String actorId = authentication.getName();
        String actorTenantId = resolveAuthTenantId(authentication);
        String actorType = TenantConstants.SYSTEM_TENANT_ID.equals(actorTenantId) ? "system" : "user";
        AuditAction action = resolveAction(request.getMethod(), request.getPath());
        String requestId = resolveRequestId(request);
        String targetType = resolveTargetType(request.getPath());

        return Flux.from(chain.proceed(request))
            .doOnNext(response -> recordSafely(
                actorId,
                actorType,
                action,
                targetType,
                null,
                response.getStatus().getCode() >= 400 ? "fail" : "success",
                null,
                requestId
            ))
            .doOnError(throwable -> recordSafely(
                actorId,
                actorType,
                action,
                targetType,
                null,
                "fail",
                throwable.toString(),
                requestId
            ));
    }

    private void recordSafely(
        String actorId,
        String actorType,
        AuditAction action,
        String targetType,
        String targetId,
        String status,
        String errorMessage,
        String requestId
    ) {
        try {
            auditService.record(actorId, actorType, action, targetType, targetId, status, errorMessage, requestId);
        } catch (RuntimeException ignored) {
            // audit failure must not affect business responses
        }
    }

    private String resolveAuthTenantId(Authentication authentication) {
        Object tenantClaim = authentication.getAttributes().get("tenantId");
        if (tenantClaim == null) {
            return null;
        }
        return tenantClaim.toString();
    }

    private String resolveRequestId(HttpRequest<?> request) {
        String requestId = request.getHeaders().get("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            return UlidCreator.getUlid().toString();
        }
        return requestId.trim();
    }

    private AuditAction resolveAction(HttpMethod method, String path) {
        if (path != null && path.contains("/export")) {
            return AuditAction.EXPORT;
        }
        if (path != null && path.contains("/config")) {
            return AuditAction.CONFIG_CHANGE;
        }
        if (HttpMethod.POST.equals(method)) {
            return AuditAction.CREATE;
        }
        if (HttpMethod.PUT.equals(method) || HttpMethod.PATCH.equals(method)) {
            return AuditAction.UPDATE;
        }
        if (HttpMethod.DELETE.equals(method)) {
            return AuditAction.DELETE;
        }
        return AuditAction.UPDATE;
    }

    private String resolveTargetType(String path) {
        if (path == null || path.isBlank()) {
            return "unknown";
        }
        String[] segments = path.split("/");
        int index = 0;
        while (index < segments.length && segments[index].isBlank()) {
            index++;
        }
        if (index < segments.length && "api".equals(segments[index])) {
            index++;
        }
        if (index < segments.length && "admin".equals(segments[index])) {
            index++;
        }
        if (index < segments.length && segments[index].matches("v\\d+")) {
            index++;
        }
        if (index >= segments.length || segments[index].isBlank()) {
            return "unknown";
        }
        return segments[index];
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
