package com.xiaoyi.integration.staging.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.integration.staging.entity.RawWeworkContact;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface RawWeworkContactRepository extends CrudRepository<RawWeworkContact, String> {
    RawWeworkContact save(RawWeworkContact entity);
    RawWeworkContact update(RawWeworkContact entity);
    Optional<RawWeworkContact> findByIdAndTenantId(String id, String tenantId);
    List<RawWeworkContact> findByTenantIdAndIdIn(String tenantId, Collection<String> ids);
    Optional<RawWeworkContact> findByTenantIdAndSourceConfigIdAndExternalUserid(String tenantId, String sourceConfigId, String externalUserid);
}
