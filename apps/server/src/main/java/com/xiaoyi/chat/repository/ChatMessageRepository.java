package com.xiaoyi.chat.repository;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface ChatMessageRepository extends CrudRepository<ChatMessage, String> {
    Optional<ChatMessage> findByProviderAndProviderMessageIdAndTenantId(String provider, String providerMessageId, String tenantId);

    Optional<ChatMessage> findByIdAndTenantId(String id, String tenantId);

    List<ChatMessage> findByConversationKeyAndTenantIdOrderByOccurredAtAsc(String conversationKey, String tenantId);

    List<ChatMessage> findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc(String conversationKey, String tenantId);

    List<ChatMessage> findByConversationKeyAndTenantIdAndRecalledFalse(String conversationKey, String tenantId, Pageable pageable);

    long countByConversationKeyAndTenantId(String conversationKey, String tenantId);
}
