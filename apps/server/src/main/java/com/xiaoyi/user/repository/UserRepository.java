package com.xiaoyi.user.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.user.entity.User;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface UserRepository extends GenericRepository<User, String> {
    User save(User user);

    User update(User user);

    Optional<User> findByUsernameAndTenantId(String username, String tenantId);

    Optional<User> findByIdAndTenantId(String id, String tenantId);

    boolean existsByUsernameAndTenantId(String username, String tenantId);

    List<User> findByTenantIdAndEnabledTrue(String tenantId);
}
