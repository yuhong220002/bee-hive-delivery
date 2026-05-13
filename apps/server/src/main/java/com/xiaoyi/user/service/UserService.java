package com.xiaoyi.user.service;

import com.xiaoyi.auth.config.DefaultAdminProperties;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mindrot.jbcrypt.BCrypt;

import java.util.List;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final DefaultAdminProperties defaultAdminProperties;
    private final TenantContextAccessor tenantContextAccessor;

    @PostConstruct
    public void initDefaultAdmin() {
        if (!defaultAdminProperties.isEnabled()) {
            return;
        }

        tenantContextAccessor.withTenantId(TenantConstants.SYSTEM_TENANT_ID, () -> {
            String username = defaultAdminProperties.getUsername();
            String tenantId = TenantConstants.SYSTEM_TENANT_ID;
            if (userRepository.existsByUsernameAndTenantId(username, tenantId)) {
                return;
            }

            User admin = new User();
            admin.setUsername(username);
            admin.setPassword(BCrypt.hashpw(defaultAdminProperties.getPassword(), BCrypt.gensalt()));
            admin.setNickname(defaultAdminProperties.getNickname());
            admin.setStatus(defaultAdminProperties.getStatus());
            admin.setEnabled(true);
            admin.setRoleId(defaultAdminProperties.getRole());
            userRepository.save(admin);
            log.info("默认管理员账号已初始化: {}", username);
        });
    }

    public Optional<User> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String tenantId = tenantContextAccessor.getTenantIdOrSystem();
        return userRepository.findByUsernameAndTenantId(username, tenantId);
    }

    public boolean checkPassword(String rawPassword, String hashedPassword) {
        if (rawPassword == null || hashedPassword == null) {
            return false;
        }
        return BCrypt.checkpw(rawPassword, hashedPassword);
    }

    public void changePassword(User user, String newPassword) {
        user.setPassword(BCrypt.hashpw(newPassword, BCrypt.gensalt()));
        userRepository.update(user);
    }

    public void updateActiveTokenId(String userId, String tenantId, String activeTokenId) {
        User user = userRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new IllegalStateException("User not found: " + userId));
        user.setActiveTokenId(activeTokenId);
        userRepository.update(user);
    }

    public List<User> getUsersByTenantId(String tenantId) {
        return userRepository.findByTenantIdAndEnabledTrue(tenantId);
    }
}
