package com.xiaoyi.user;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.repository.UserRepository;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@MicronautTest
class UserUsernameUniqueTest {

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Inject
    UserRepository userRepository;

    @Inject
    EntityManager entityManager;

    @Test
    void rejectsDuplicateUsernameInSameTenant() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        String username = "user-" + UlidCreator.getUlid();

        tenantContextAccessor.withTenantId(tenantId, () -> {
            User user = new User();
            user.setUsername(username);
            user.setPassword("pass");
            userRepository.save(user);
            entityManager.flush();
        });

        assertThrows(RuntimeException.class, () -> tenantContextAccessor.withTenantId(tenantId, () -> {
            User user = new User();
            user.setUsername(username);
            user.setPassword("pass");
            userRepository.save(user);
            entityManager.flush();
            return null;
        }));
    }

    @Test
    void allowsDuplicateUsernameAcrossTenants() {
        String username = "user-" + UlidCreator.getUlid();
        String tenantA = "tenant-a-" + UlidCreator.getUlid();
        String tenantB = "tenant-b-" + UlidCreator.getUlid();

        User userA = tenantContextAccessor.withTenantId(tenantA, () -> {
            User user = new User();
            user.setUsername(username);
            user.setPassword("pass");
            return userRepository.save(user);
        });
        User userB = tenantContextAccessor.withTenantId(tenantB, () -> {
            User user = new User();
            user.setUsername(username);
            user.setPassword("pass");
            return userRepository.save(user);
        });

        assertNotNull(userA.getId());
        assertNotNull(userB.getId());
    }
}
