package com.xiaoyi.common.filter;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextElement;
import io.micronaut.core.order.Ordered;
import io.micronaut.core.propagation.PropagatedContext;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Filter;
import io.micronaut.http.filter.HttpServerFilter;
import io.micronaut.http.filter.ServerFilterChain;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Filter("/**")
@Slf4j
public class TenantHeaderFilter implements HttpServerFilter, Ordered {
    private static final List<String> PATH_WHITELIST_PREFIXES = List.of(
        "/health",
        "/metrics",
        "/env",
        "/prometheus",
        "/swagger",
        "/swagger-ui",
        "/chatly/callback",
        "/api/messages",
        "/api/admin/v1/auth/login",
        "/api/auth/"
    );
    private static final List<String> LOGIN_PATH_PREFIXES = List.of(
        "/chatly/callback",
        "/api/admin/v1/auth/login"
    );

    private final Counter fallbackCounter;

    public TenantHeaderFilter(MeterRegistry meterRegistry) {
        this.fallbackCounter = meterRegistry.counter("tenant.resolve.fallback.count");
    }

    @Override
    public int getOrder() {
        return 100;
    }

    @Override
    public Publisher<MutableHttpResponse<?>> doFilter(HttpRequest<?> request, ServerFilterChain chain) {
        long startNanos = System.nanoTime();
        if (isWhitelisted(request.getPath())) {
            String tenantId = resolveTenantIdForLog(request);
            if (isLoginPath(request.getPath())) {
                PropagatedContext context = PropagatedContext.getOrEmpty()
                    .plus(new TenantContextElement(tenantId));
                return Flux.defer(() -> context.propagate(() -> Flux.from(chain.proceed(request))))
                    .doOnNext(response -> logSuccess(request, response, startNanos, tenantId))
                    .doOnError(throwable -> logError(request, throwable, startNanos, tenantId));
            }
            return Flux.from(chain.proceed(request))
                .doOnNext(response -> logSuccess(request, response, startNanos, tenantId))
                .doOnError(throwable -> logError(request, throwable, startNanos, tenantId));
        }

        String tenantId = request.getHeaders().get(TenantConstants.TENANT_HEADER);
        if (tenantId == null || tenantId.isBlank()) {
            fallbackCounter.increment();
            return Flux.just(HttpResponse.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(400, "tenantId缺失")));
        } else {
            tenantId = tenantId.trim();
        }

        PropagatedContext context = PropagatedContext.getOrEmpty()
            .plus(new TenantContextElement(tenantId));

        String resolvedTenantId = tenantId;
        return Flux.defer(() -> context.propagate(() -> Flux.from(chain.proceed(request))))
            .doOnNext(response -> logSuccess(request, response, startNanos, resolvedTenantId))
            .doOnError(throwable -> logError(request, throwable, startNanos, resolvedTenantId));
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

    private boolean isLoginPath(String path) {
        if (path == null) {
            return false;
        }
        for (String prefix : LOGIN_PATH_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private String resolveTenantIdForLog(HttpRequest<?> request) {
        String tenantId = request.getHeaders().get(TenantConstants.TENANT_HEADER);
        if (tenantId == null || tenantId.isBlank()) {
            return TenantConstants.SYSTEM_TENANT_ID;
        }
        return tenantId.trim();
    }

    private void logSuccess(
        HttpRequest<?> request,
        MutableHttpResponse<?> response,
        long startNanos,
        String tenantId
    ) {
        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
        log.info(
            "request method={} path={} status={} durationMs={} tenantId={}",
            request.getMethodName(),
            request.getPath(),
            response.getStatus().getCode(),
            durationMs,
            tenantId
        );
    }

    private void logError(HttpRequest<?> request, Throwable throwable, long startNanos, String tenantId) {
        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
        log.warn(
            "request method={} path={} status=ERROR durationMs={} tenantId={} error={}",
            request.getMethodName(),
            request.getPath(),
            durationMs,
            tenantId,
            throwable.toString()
        );
    }
}
