package com.xiaoyi.juzi.repository;

import com.xiaoyi.common.tenant.TenantFiltering;
import com.xiaoyi.juzi.entity.UserRequestStatus;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.CrudRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@TenantFiltering
public interface UserRequestStatusRepository extends CrudRepository<UserRequestStatus, String> {
    Optional<UserRequestStatus> findFirstByConversationIdAndTenantIdAndStatusOrderByCreatedTimeDesc(
        String conversationId,
        String tenantId,
        String status
    );

    Optional<UserRequestStatus> findByRequestId(String requestId);

    @Query("UPDATE xy_user_request_status SET status = :status, updatedTime = :updatedTime WHERE requestId = :requestId")
    int updateStatusByRequestId(String requestId, String status, LocalDateTime updatedTime);

    @Query("FROM xy_user_request_status WHERE tenantId = :tenantId AND status = :status AND createdTime < :timeout")
    List<UserRequestStatus> findTimeoutRequests(String tenantId, String status, LocalDateTime timeout);

    @Query("UPDATE xy_user_request_status SET status = :newStatus, updatedTime = :updatedTime WHERE tenantId = :tenantId AND status = :status AND createdTime < :timeout")
    int markTimeoutRequests(String tenantId, String status, String newStatus, LocalDateTime timeout, LocalDateTime updatedTime);
}
