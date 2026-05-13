package com.xiaoyi.audit.repository;

import com.xiaoyi.audit.entity.AuditLog;
import com.xiaoyi.common.tenant.TenantFiltering;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.util.List;

@Repository
@TenantFiltering
public interface AuditLogRepository extends GenericRepository<AuditLog, String> {
    AuditLog save(AuditLog log);

    List<AuditLog> findByTenantId(String tenantId);
}
