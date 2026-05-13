package com.xiaoyi.juzi.service;

import com.xiaoyi.juzi.entity.UserRequestStatus;
import com.xiaoyi.juzi.repository.UserRequestStatusRepository;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.List;
import java.util.UUID;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class RequestStatusService {
    private final UserRequestStatusRepository userRequestStatusRepository;
    private final ConcurrentMap<String, ReentrantLock> conversationLocks = new ConcurrentHashMap<>();

    public enum ClaimStatus {
        NEW_REQUEST,
        INTERRUPTED_AND_NEW,
        ERROR
    }

    public record StatusClaimResult(ClaimStatus status, String requestId) {
        public static StatusClaimResult newRequest(String requestId) {
            return new StatusClaimResult(ClaimStatus.NEW_REQUEST, requestId);
        }

        public static StatusClaimResult interruptedAndNew(String requestId) {
            return new StatusClaimResult(ClaimStatus.INTERRUPTED_AND_NEW, requestId);
        }

        public static StatusClaimResult error() {
            return new StatusClaimResult(ClaimStatus.ERROR, null);
        }
    }

    @Transactional
    public StatusClaimResult checkAndSetStatus(String conversationId, String userId, String tenantId, String messageId) {
        String lockKey = buildLockKey(tenantId, conversationId);
        ReentrantLock lock = conversationLocks.computeIfAbsent(lockKey, ignored -> new ReentrantLock());
        lock.lock();
        try {
            boolean interrupted = false;
            var existing = userRequestStatusRepository
                .findFirstByConversationIdAndTenantIdAndStatusOrderByCreatedTimeDesc(
                    conversationId,
                    tenantId,
                    UserRequestStatus.Status.PROCESSING
                );
            if (existing.isPresent()) {
                userRequestStatusRepository.updateStatusByRequestId(
                    existing.get().getRequestId(),
                    UserRequestStatus.Status.INTERRUPTED,
                    LocalDateTime.now()
                );
                interrupted = true;
            }

            UserRequestStatus status = new UserRequestStatus();
            status.setConversationId(conversationId);
            status.setUserId(userId);
            String requestId = UUID.randomUUID().toString();
            status.setRequestId(requestId);
            status.setStatus(UserRequestStatus.Status.PROCESSING);
            status.setMessageId(messageId);
            userRequestStatusRepository.save(status);
            return interrupted ? StatusClaimResult.interruptedAndNew(requestId) : StatusClaimResult.newRequest(requestId);
        } catch (Exception e) {
            log.error("request status check failed conversationId={} error={}", conversationId, e.toString());
            return StatusClaimResult.error();
        } finally {
            lock.unlock();
            if (!lock.hasQueuedThreads()) {
                conversationLocks.remove(lockKey, lock);
            }
        }
    }

    public boolean isValid(String conversationId, String tenantId, String requestId) {
        return userRequestStatusRepository
            .findFirstByConversationIdAndTenantIdAndStatusOrderByCreatedTimeDesc(
                conversationId,
                tenantId,
                UserRequestStatus.Status.PROCESSING
            )
            .map(status -> requestId.equals(status.getRequestId()))
            .orElse(false);
    }

    @Transactional
    public void complete(String conversationId, String tenantId, String requestId) {
        userRequestStatusRepository
            .findFirstByConversationIdAndTenantIdAndStatusOrderByCreatedTimeDesc(
                conversationId,
                tenantId,
                UserRequestStatus.Status.PROCESSING
            )
            .filter(status -> requestId.equals(status.getRequestId()))
            .ifPresent(status -> userRequestStatusRepository.updateStatusByRequestId(
                requestId,
                UserRequestStatus.Status.COMPLETED,
                LocalDateTime.now()
            ));
    }

    @Transactional
    public int cleanupTimeoutRequests(String tenantId) {
        return userRequestStatusRepository.markTimeoutRequests(
            tenantId,
            UserRequestStatus.Status.PROCESSING,
            UserRequestStatus.Status.TIMEOUT,
            LocalDateTime.now().minusMinutes(5),
            LocalDateTime.now()
        );
    }

    public long getProcessingCount(String tenantId) {
        List<UserRequestStatus> list = userRequestStatusRepository.findTimeoutRequests(
            tenantId,
            UserRequestStatus.Status.PROCESSING,
            LocalDateTime.now().plusYears(100)
        );
        return list.size();
    }

    private String buildLockKey(String tenantId, String conversationId) {
        return tenantId + "::" + conversationId;
    }

}
