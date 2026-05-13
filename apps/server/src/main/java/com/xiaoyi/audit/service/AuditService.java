package com.xiaoyi.audit.service;

import com.xiaoyi.audit.entity.AuditLog;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.repository.AuditLogRepository;
import jakarta.inject.Singleton;

@Singleton
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public AuditLog record(String actorId, String actorType, AuditAction action, String targetType, String targetId, String status, String errorMessage, String requestId) {
        AuditLog log = new AuditLog();
        log.setActorId(actorId);
        log.setActorType(actorType);
        log.setAction(action);
        log.setResourceType(resolveResourceType(targetType));
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setStatus(status);
        log.setErrorMessage(errorMessage);
        log.setRequestId(requestId);
        return auditLogRepository.save(log);
    }

    private String resolveResourceType(String targetType) {
        if (targetType == null || targetType.isBlank()) {
            return "UNKNOWN";
        }
        return targetType;
    }
}
