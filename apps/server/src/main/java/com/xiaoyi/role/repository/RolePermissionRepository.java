package com.xiaoyi.role.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.role.entity.RolePermission;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.util.List;

@Repository
@TenantFiltering
public interface RolePermissionRepository extends GenericRepository<RolePermission, String> {
    RolePermission save(RolePermission rolePermission);
    List<RolePermission> findByRoleId(String roleId);
    void deleteByRoleId(String roleId);
}
