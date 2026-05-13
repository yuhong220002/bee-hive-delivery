package com.xiaoyi.role.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.role.entity.Role;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.util.Optional;
import java.util.List;

@Repository
@TenantFiltering
public interface RoleRepository extends GenericRepository<Role, String> {
    Role save(Role role);
    Optional<Role> findByIdAndTenantId(String id, String tenantId);
    Optional<Role> findByRoleNameAndTenantId(String roleName, String tenantId);
    List<Role> findByTenantId(String tenantId);
}
