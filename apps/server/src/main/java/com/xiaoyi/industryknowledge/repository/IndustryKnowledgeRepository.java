package com.xiaoyi.industryknowledge.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.industryknowledge.entity.IndustryKnowledge;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.PageableRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface IndustryKnowledgeRepository extends PageableRepository<IndustryKnowledge, String> {
    IndustryKnowledge save(IndustryKnowledge knowledge);

    IndustryKnowledge update(IndustryKnowledge knowledge);

    Optional<IndustryKnowledge> findByIdAndTenantId(String id, String tenantId);

    List<IndustryKnowledge> findByTenantIdOrderByUpdatedTimeDesc(String tenantId);
}
