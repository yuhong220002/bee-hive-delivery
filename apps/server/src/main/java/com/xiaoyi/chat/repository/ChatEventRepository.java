package com.xiaoyi.chat.repository;

import com.xiaoyi.chat.entity.ChatEvent;
import com.xiaoyi.chat.entity.ChatEventProcessingStatus;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface ChatEventRepository extends CrudRepository<ChatEvent, String> {
    Optional<ChatEvent> findByProviderAndProviderEventIdAndTenantId(String provider, String providerEventId, String tenantId);

    List<ChatEvent> findByProcessingStatusAndTenantIdOrderByReceivedAtAsc(ChatEventProcessingStatus processingStatus, String tenantId);

    long countByProviderAndProviderEventIdAndTenantId(String provider, String providerEventId, String tenantId);
}
