package com.xiaoyi.common.tenant;

import io.micronaut.aop.InterceptorBean;
import io.micronaut.aop.MethodInterceptor;
import io.micronaut.aop.MethodInvocationContext;
import io.micronaut.core.annotation.Order;
import io.micronaut.core.order.Ordered;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;

@Singleton
@InterceptorBean(TenantFiltering.class)
@Order(Ordered.LOWEST_PRECEDENCE)
public class TenantFilteringInterceptor implements MethodInterceptor<Object, Object> {
    private final EntityManager entityManager;

    public TenantFilteringInterceptor(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Object intercept(MethodInvocationContext<Object, Object> context) {
        String tenantId = TenantContextUtils.requireTenantId();
        Session session;
        try {
            session = entityManager.unwrap(Session.class);
        } catch (RuntimeException ex) {
            return context.proceed();
        }
        session.enableFilter("tenantFilter").setParameter("tenantId", tenantId);
        try {
            return context.proceed();
        } finally {
            session.disableFilter("tenantFilter");
        }
    }
}
