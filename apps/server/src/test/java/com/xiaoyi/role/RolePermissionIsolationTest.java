package com.xiaoyi.role;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.role.entity.Permission;
import com.xiaoyi.role.entity.Role;
import com.xiaoyi.role.entity.RolePermission;
import com.xiaoyi.role.repository.PermissionRepository;
import com.xiaoyi.role.repository.RolePermissionRepository;
import com.xiaoyi.role.repository.RoleRepository;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MicronautTest
class RolePermissionIsolationTest {

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Inject
    RoleRepository roleRepository;

    @Inject
    PermissionRepository permissionRepository;

    @Inject
    RolePermissionRepository rolePermissionRepository;

    @Test
    void isolatesRolePermissionByTenant() {
        String tenantA = "tenant-a-" + UlidCreator.getUlid();
        String tenantB = "tenant-b-" + UlidCreator.getUlid();

        Role roleA = tenantContextAccessor.withTenantId(tenantA, () -> {
            Role role = new Role();
            role.setRoleName("role-a-" + UlidCreator.getUlid());
            return roleRepository.save(role);
        });
        Permission permissionA = tenantContextAccessor.withTenantId(tenantA, () -> {
            Permission permission = new Permission();
            permission.setPermissionCode("perm-a-" + UlidCreator.getUlid());
            permission.setPermissionName("perm-a");
            permission.setCategory("action");
            return permissionRepository.save(permission);
        });
        tenantContextAccessor.withTenantId(tenantA, () -> {
            RolePermission rp = new RolePermission();
            rp.setRoleId(roleA.getId());
            rp.setPermissionId(permissionA.getId());
            rolePermissionRepository.save(rp);
        });

        Role roleB = tenantContextAccessor.withTenantId(tenantB, () -> {
            Role role = new Role();
            role.setRoleName("role-b-" + UlidCreator.getUlid());
            return roleRepository.save(role);
        });
        Permission permissionB = tenantContextAccessor.withTenantId(tenantB, () -> {
            Permission permission = new Permission();
            permission.setPermissionCode("perm-b-" + UlidCreator.getUlid());
            permission.setPermissionName("perm-b");
            permission.setCategory("action");
            return permissionRepository.save(permission);
        });
        tenantContextAccessor.withTenantId(tenantB, () -> {
            RolePermission rp = new RolePermission();
            rp.setRoleId(roleB.getId());
            rp.setPermissionId(permissionB.getId());
            rolePermissionRepository.save(rp);
        });

        List<RolePermission> tenantAResults = tenantContextAccessor.withTenantId(
            tenantA,
            () -> rolePermissionRepository.findByRoleId(roleA.getId())
        );
        assertEquals(1, tenantAResults.size());

        List<RolePermission> tenantBResults = tenantContextAccessor.withTenantId(
            tenantB,
            () -> rolePermissionRepository.findByRoleId(roleA.getId())
        );
        assertEquals(0, tenantBResults.size());
    }
}
