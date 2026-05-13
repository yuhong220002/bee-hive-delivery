package com.xiaoyi.juzi.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.juzi.entity.AIMessage;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface AIMessageRepository extends CrudRepository<AIMessage, String> {
    List<AIMessage> findByConversationIdAndTenantIdOrderByTimestampAsc(String conversationId, String tenantId);

    List<AIMessage> findBySessionIdAndTenantIdOrderByTimestampAsc(String sessionId, String tenantId);

    Optional<AIMessage> findByExternalMessageIdAndTenantId(String externalMessageId, String tenantId);

    List<AIMessage> findTop100ByConversationIdAndTenantIdOrderByTimestampDesc(String conversationId, String tenantId);

    List<AIMessage> findTop100BySessionIdAndTenantIdOrderByTimestampDesc(String sessionId, String tenantId);

    long countByConversationIdAndTenantId(String conversationId, String tenantId);
}
