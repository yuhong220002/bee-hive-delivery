package com.xiaoyi.tenant.service;

import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.role.entity.Role;
import com.xiaoyi.role.repository.RoleRepository;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.repository.UserRepository;
import jakarta.inject.Singleton;

import java.util.Optional;

@Singleton
public class TenantAccessService {
    private static final String SUPER_ADMIN_ROLE_NAME = "super_admin";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public TenantAccessService(UserRepository userRepository,
                               RoleRepository roleRepository,
                               TenantContextAccessor tenantContextAccessor) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    public boolean isSuperAdmin(String userId, String tenantId) {
        if (userId == null || userId.isBlank() || tenantId == null || tenantId.isBlank()) {
            return false;
        }
        if (TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            return true;
        }
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            Optional<User> userOpt = userRepository.findByIdAndTenantId(userId, tenantId);
            if (userOpt.isEmpty()) {
                return false;
            }
            String roleId = userOpt.get().getRoleId();
            if (roleId == null || roleId.isBlank()) {
                return false;
            }
            if (SUPER_ADMIN_ROLE_NAME.equals(roleId)) {
                return true;
            }
            return roleRepository.findByIdAndTenantId(roleId, tenantId)
                .map(Role::getRoleName)
                .filter(SUPER_ADMIN_ROLE_NAME::equals)
                .isPresent();
        });
    }
}
