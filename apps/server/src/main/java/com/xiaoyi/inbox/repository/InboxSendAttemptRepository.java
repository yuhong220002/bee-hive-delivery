package com.xiaoyi.inbox.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.inbox.entity.InboxSendAttempt;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface InboxSendAttemptRepository extends CrudRepository<InboxSendAttempt, String> {
    InboxSendAttempt save(InboxSendAttempt entity);

    InboxSendAttempt update(InboxSendAttempt entity);

    Optional<InboxSendAttempt> findByIdAndTenantId(String id, String tenantId);

    Optional<InboxSendAttempt> findByConversationKeyAndIdempotencyKeyAndTenantId(String conversationKey, String idempotencyKey, String tenantId);

    Optional<InboxSendAttempt> findByProviderRequestIdAndTenantId(String providerRequestId, String tenantId);

    List<InboxSendAttempt> findByConversationKeyAndTenantIdOrderByCreatedTimeDesc(String conversationKey, String tenantId);
}
