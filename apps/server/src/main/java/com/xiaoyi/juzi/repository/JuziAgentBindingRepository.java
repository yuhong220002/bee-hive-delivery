package com.xiaoyi.juzi.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziAgentBindingStatus;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface JuziAgentBindingRepository extends CrudRepository<JuziAgentBinding, String> {

    Optional<JuziAgentBinding> findByBindingId(String bindingId);

    Optional<JuziAgentBinding> findByBindingIdAndStatus(String bindingId, JuziAgentBindingStatus status);

    List<JuziAgentBinding> findByTenantIdOrderByUpdatedTimeDesc(String tenantId);

    List<JuziAgentBinding> findByAgentId(String agentId);

    boolean existsByBindingId(String bindingId);

    void deleteByBindingId(String bindingId);
}
