package com.xiaoyi.auth.service;

import com.xiaoyi.user.entity.User;
import com.xiaoyi.role.entity.Permission;
import com.xiaoyi.role.entity.RolePermission;
import com.xiaoyi.role.repository.PermissionRepository;
import com.xiaoyi.role.repository.RolePermissionRepository;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.stream.Collectors;

@Singleton
public class UserPermissionService {

    @Inject
    private RolePermissionRepository rolePermissionRepository;

    @Inject
    private PermissionRepository permissionRepository;

    public List<String> resolvePermissions(User user) {
        if (user == null || user.getRoleId() == null) {
            return List.of();
        }

        List<String> permissionIds = rolePermissionRepository.findByRoleId(user.getRoleId())
                .stream()
                .map(RolePermission::getPermissionId)
                .collect(Collectors.toList());

        if (permissionIds.isEmpty()) {
            return List.of();
        }

        return permissionIds.stream()
                .map(id -> permissionRepository.findByIdAndTenantId(id, user.getTenantId()))
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .map(Permission::getPermissionCode)
                .collect(Collectors.toList());
    }
}
