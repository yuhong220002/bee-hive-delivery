package com.xiaoyi.inbox.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.Optional;

@Repository
@TenantFiltering
public interface InboxCustomerProfileRepository extends CrudRepository<InboxCustomerProfile, String> {
    InboxCustomerProfile save(InboxCustomerProfile entity);

    InboxCustomerProfile update(InboxCustomerProfile entity);

    Optional<InboxCustomerProfile> findByCustomerKeyAndTenantId(String customerKey, String tenantId);
}
