package com.xiaoyi.site.repository;

import com.xiaoyi.user.entity.User;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

/**
 * Global user lookup without tenant filtering.
 * Used by site registration for cross-tenant uniqueness checks (e.g. phone).
 */
@Repository
public interface GlobalUserRepository extends GenericRepository<User, String> {
    boolean existsByPhone(String phone);
}
