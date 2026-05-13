package com.xiaoyi.inbox.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.inbox.entity.InboxConversationStateLog;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;

@Repository
@TenantFiltering
public interface InboxConversationStateLogRepository extends CrudRepository<InboxConversationStateLog, String> {
    InboxConversationStateLog save(InboxConversationStateLog entity);

    List<InboxConversationStateLog> findTop50ByConversationKeyAndTenantIdOrderByCreatedTimeDesc(String conversationKey, String tenantId);

    @Query("""
        SELECT log FROM xy_inbox_conversation_state_log log
        WHERE log.conversationKey = :conversationKey
          AND log.tenantId = :tenantId
        ORDER BY log.createdTime ASC, log.id ASC
        """)
    List<InboxConversationStateLog> findByConversationKeyAndTenantIdOrderByCreatedTimeAscIdAsc(String conversationKey, String tenantId);
}
