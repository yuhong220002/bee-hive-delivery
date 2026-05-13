package com.xiaoyi.chat.repository;

import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface ChatParticipantRepository extends CrudRepository<ChatParticipant, String> {
    Optional<ChatParticipant> findByCustomerKeyAndTenantId(String customerKey, String tenantId);
}
