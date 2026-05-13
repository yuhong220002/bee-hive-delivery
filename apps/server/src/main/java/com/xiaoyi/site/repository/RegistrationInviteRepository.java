package com.xiaoyi.site.repository;

import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.enums.InviteSourceType;
import com.xiaoyi.site.enums.RegistrationInviteStatus;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RegistrationInviteRepository extends GenericRepository<RegistrationInvite, String> {
    RegistrationInvite save(RegistrationInvite registrationInvite);

    RegistrationInvite update(RegistrationInvite registrationInvite);

    Optional<RegistrationInvite> findById(String id);

    Optional<RegistrationInvite> findByInviteCode(String code);

    Optional<RegistrationInvite> findBySourceTypeAndSourceConfigIdAndSourceUserIdAndStatus(
        InviteSourceType sourceType,
        String sourceConfigId,
        String sourceUserId,
        RegistrationInviteStatus status
    );

    List<RegistrationInvite> findAll();

    @Query(value = """
        UPDATE xy_registration_invite
        SET status = 'USED', used_at = :usedAt, updated_time = :usedAt
        WHERE id = :id
          AND status = 'ISSUED'
        """, nativeQuery = true)
    long claimAsUsed(String id, LocalDateTime usedAt);
}
