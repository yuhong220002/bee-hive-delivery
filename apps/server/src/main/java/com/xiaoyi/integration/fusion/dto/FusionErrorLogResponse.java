package com.xiaoyi.integration.fusion.dto;

import com.xiaoyi.integration.fusion.entity.FusionErrorLog;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record FusionErrorLogResponse(
    String id,
    String sourceType,
    String resourceType,
    String rawRecordId,
    String sourceRecordId,
    String errorType,
    String errorMessage,
    boolean resolved,
    LocalDateTime resolvedAt
) {
    public static FusionErrorLogResponse from(FusionErrorLog log) {
        return new FusionErrorLogResponse(
            log.getId(),
            log.getSourceType(),
            log.getResourceType(),
            log.getRawRecordId(),
            log.getSourceRecordId(),
            log.getErrorType(),
            log.getErrorMessage(),
            log.isResolved(),
            log.getResolvedAt()
        );
    }
}
