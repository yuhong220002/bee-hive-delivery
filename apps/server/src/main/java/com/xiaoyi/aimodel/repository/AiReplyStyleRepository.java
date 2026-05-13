package com.xiaoyi.aimodel.repository;

import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AiReplyStyleRepository extends CrudRepository<AiReplyStyle, String> {

    AiReplyStyle save(AiReplyStyle replyStyle);

    AiReplyStyle update(AiReplyStyle replyStyle);

    Optional<AiReplyStyle> findByIdAndTenantId(String id, String tenantId);

    Optional<AiReplyStyle> findByStyleCodeAndTenantId(String styleCode, String tenantId);

    boolean existsByStyleCodeAndTenantId(String styleCode, String tenantId);

    List<AiReplyStyle> findByTenantId(String tenantId);

    List<AiReplyStyle> findByTenantIdAndCategory(String tenantId, AiConfigCategory category);

    List<AiReplyStyle> findByTenantIdAndStatus(String tenantId, AiConfigStatus status);
}
