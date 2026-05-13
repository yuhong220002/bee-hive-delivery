package com.xiaoyi.site.repository;

import com.xiaoyi.site.entity.TenantSourceBinding;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.util.Optional;

@Repository
public interface TenantSourceBindingRepository extends GenericRepository<TenantSourceBinding, String> {
    TenantSourceBinding save(TenantSourceBinding tenantSourceBinding);

    Optional<TenantSourceBinding> findByRegistrationInviteId(String registrationInviteId);

    Optional<TenantSourceBinding> findByTenantId(String tenantId);
}
