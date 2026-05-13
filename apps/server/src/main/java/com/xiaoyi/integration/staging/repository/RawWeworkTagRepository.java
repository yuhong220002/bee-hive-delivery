package com.xiaoyi.integration.staging.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.integration.staging.entity.RawWeworkTag;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface RawWeworkTagRepository extends CrudRepository<RawWeworkTag, String> {
    RawWeworkTag save(RawWeworkTag entity);
    RawWeworkTag update(RawWeworkTag entity);
    Optional<RawWeworkTag> findByIdAndTenantId(String id, String tenantId);
    List<RawWeworkTag> findByTenantIdAndIdIn(String tenantId, Collection<String> ids);
    Optional<RawWeworkTag> findByTenantIdAndSourceConfigIdAndTagTypeAndSourceTagId(String tenantId, String sourceConfigId, String tagType, String sourceTagId);
}
