package com.xiaoyi.common.filter;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.repository.UserRepository;
import io.micronaut.core.order.Ordered;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MutableHttpResponse;
import io.micronaut.http.annotation.Filter;
import io.micronaut.http.filter.HttpServerFilter;
import io.micronaut.http.filter.ServerFilterPhase;
import io.micronaut.http.filter.ServerFilterChain;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.filters.SecurityFilter;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Flux;

import java.util.Optional;

@Filter("/**")
@ExecuteOn(TaskExecutors.BLOCKING)
@Slf4j
public class ActiveTokenValidationFilter implements HttpServerFilter, Ordered {
    private final UserRepository userRepository;

    public ActiveTokenValidationFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public int getOrder() {
        return ServerFilterPhase.SECURITY.after();
    }

    @Override
    public Publisher<MutableHttpResponse<?>> doFilter(HttpRequest<?> request, ServerFilterChain chain) {
        Optional<Authentication> authOpt = request.getAttribute(SecurityFilter.AUTHENTICATION, Authentication.class);
        if (authOpt.isEmpty()) {
            return chain.proceed(request);
        }

        Authentication auth = authOpt.get();
        Object jti = auth.getAttributes().get("jti");
        if (jti == null) {
            return Flux.just(HttpResponse.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(40101, "您的账号已在其他设备登录，请重新登录")));
        }

        String userId = auth.getName();
        String tenantId = (String) auth.getAttributes().get("tenantId");
        Optional<User> userOpt = userRepository.findByIdAndTenantId(userId, tenantId);

        if (userOpt.isEmpty()) {
            return Flux.just(HttpResponse.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(40101, "您的账号已在其他设备登录，请重新登录")));
        }

        log.debug("activeTokenFilter jti={} dbJti={} userId={}", jti, userOpt.get().getActiveTokenId(), userId);

        if (userOpt.get().getActiveTokenId() == null
            || !jti.toString().equals(userOpt.get().getActiveTokenId())) {
            return Flux.just(HttpResponse.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(40101, "您的账号已在其他设备登录，请重新登录")));
        }

        return chain.proceed(request);
    }
}
