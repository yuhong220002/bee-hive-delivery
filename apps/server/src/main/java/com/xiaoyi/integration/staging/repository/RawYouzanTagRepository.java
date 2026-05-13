package com.xiaoyi.integration.staging.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.integration.staging.entity.RawYouzanTag;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface RawYouzanTagRepository extends CrudRepository<RawYouzanTag, String> {
    RawYouzanTag save(RawYouzanTag entity);
    RawYouzanTag update(RawYouzanTag entity);
    Optional<RawYouzanTag> findByIdAndTenantId(String id, String tenantId);
    List<RawYouzanTag> findByTenantIdAndIdIn(String tenantId, Collection<String> ids);
    Optional<RawYouzanTag> findByTenantIdAndSourceConfigIdAndTagTypeAndSourceTagId(String tenantId, String sourceConfigId, String tagType, String sourceTagId);
}
