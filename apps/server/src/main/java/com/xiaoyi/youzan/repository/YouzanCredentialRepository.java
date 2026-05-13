package com.xiaoyi.youzan.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.youzan.entity.YouzanCredential;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface YouzanCredentialRepository extends CrudRepository<YouzanCredential, String> {
    Optional<YouzanCredential> findByIdAndTenantId(String id, String tenantId);

    Optional<YouzanCredential> findByTenantId(String tenantId);
}
