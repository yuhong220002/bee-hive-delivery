package com.xiaoyi.juzi.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface JuziWecomAccountBindingRepository extends CrudRepository<JuziWecomAccountBinding, String> {
    @Query(nativeQuery = true, value = "SELECT * FROM xy_juzi_wecom_account_binding WHERE im_bot_id = :imBotId ORDER BY updated_time DESC LIMIT 1")
    Optional<JuziWecomAccountBinding> findAnyByImBotId(String imBotId);

    @Query(nativeQuery = true, value = "SELECT * FROM xy_juzi_wecom_account_binding WHERE token_value = :tokenValue ORDER BY updated_time DESC LIMIT 1")
    Optional<JuziWecomAccountBinding> findAnyByTokenValue(String tokenValue);

    Optional<JuziWecomAccountBinding> findByTenantIdAndImBotId(String tenantId, String imBotId);

    List<JuziWecomAccountBinding> findByTenantIdOrderByUpdatedTimeDesc(String tenantId);

    Optional<JuziWecomAccountBinding> findByTenantIdAndImBotIdAndStatus(String tenantId, String imBotId, JuziWecomAccountBinding.AccountStatus status);

    @Query(nativeQuery = true, value = "SELECT * FROM xy_juzi_wecom_account_binding WHERE tenant_id = :tenantId AND status = 'ACTIVE' ORDER BY updated_time DESC")
    List<JuziWecomAccountBinding> findActiveByTenantId(String tenantId);
}
