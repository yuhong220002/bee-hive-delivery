package com.xiaoyi.common.filter;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.tenant.entity.Tenant;
import com.xiaoyi.tenant.enums.TenantStatus;
import com.xiaoyi.tenant.repository.TenantRepository;
import io.micronaut.core.order.Ordered;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Filter;
import io.micronaut.http.filter.HttpServerFilter;
import io.micronaut.http.filter.ServerFilterChain;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Flux;

import java.util.Optional;

@Filter("/**")
@ExecuteOn(TaskExecutors.BLOCKING)
public class TenantStatusFilter implements HttpServerFilter, Ordered {
    private final TenantRepository tenantRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public TenantStatusFilter(TenantRepository tenantRepository, TenantContextAccessor tenantContextAccessor) {
        this.tenantRepository = tenantRepository;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    @Override
    public int getOrder() {
        return 120;
    }

    @Override
    public Publisher<MutableHttpResponse<?>> doFilter(HttpRequest<?> request, ServerFilterChain chain) {
        String tenantId = request.getHeaders().get(TenantConstants.TENANT_HEADER);
        if (tenantId == null || tenantId.isBlank()) {
            return chain.proceed(request);
        }
        String normalizedTenantId = tenantId.trim();
        if (TenantConstants.SYSTEM_TENANT_ID.equals(normalizedTenantId)) {
            return chain.proceed(request);
        }
        Optional<Tenant> tenantOpt = tenantContextAccessor.withTenantId(
            normalizedTenantId,
            () -> tenantRepository.findByTenantId(normalizedTenantId)
        );
        if (tenantOpt.isEmpty()) {
            return Flux.just(HttpResponse.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(404, "租户不存在或已删除")));
        }
        if (TenantStatus.SUSPENDED.equals(tenantOpt.get().getStatus())) {
            return Flux.just(HttpResponse.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(403, "租户已禁用，请联系管理员")));
        }
        return chain.proceed(request);
    }
}
