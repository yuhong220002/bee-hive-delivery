package com.xiaoyi.role.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.role.entity.Permission;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.util.Optional;
import java.util.List;

@Repository
@TenantFiltering
public interface PermissionRepository extends GenericRepository<Permission, String> {
    Permission save(Permission permission);
    Optional<Permission> findByIdAndTenantId(String id, String tenantId);
    Optional<Permission> findByPermissionCodeAndTenantId(String permissionCode, String tenantId);
    List<Permission> findByTenantId(String tenantId);
}
