package com.xiaoyi.juzi.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.juzi.entity.JuziBot;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface JuziBotRepository extends CrudRepository<JuziBot, String> {
    Optional<JuziBot> findByTenantIdAndUserId(String tenantId, String userId);

    Optional<JuziBot> findByTenantIdAndImBotId(String tenantId, String imBotId);

    List<JuziBot> findByTenantId(String tenantId);

    List<JuziBot> findByTenantIdAndStatus(String tenantId, JuziBot.BotStatus status);

    Optional<JuziBot> findByTenantIdAndIsDefaultTrue(String tenantId);

    @Query("SELECT b FROM xy_juzi_bot b WHERE b.tenantId = :tenantId AND b.status = 'ACTIVE' ORDER BY b.isDefault DESC, b.lastActivityAt DESC")
    List<JuziBot> findAvailableBotsByTenantId(String tenantId);

    long countByTenantId(String tenantId);

    boolean existsByTenantIdAndUserId(String tenantId, String userId);
}
