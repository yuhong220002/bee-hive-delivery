package com.xiaoyi.inbox.sidebar;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Slf4j
@Singleton
public class InboxSidebarObservabilityService implements InboxSidebarObservabilityRecorder {
    private static final String MANUAL_REFRESH_TARGET_TYPE = "INBOX_SIDEBAR_MANUAL_REFRESH";

    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;
    private final Counter insightRequestsCounter;
    private final Counter insightCacheHitsCounter;
    private final Counter insightSkippedCounter;
    private final Counter insightFailuresCounter;
    private final Counter suggestionsRequestsCounter;
    private final Counter suggestionsCacheHitsCounter;
    private final Counter suggestionsSkippedCounter;
    private final Counter suggestionsFailuresCounter;

    public InboxSidebarObservabilityService(MeterRegistry meterRegistry, AuditService auditService, ObjectMapper objectMapper) {
        this.meterRegistry = Objects.requireNonNull(meterRegistry, "meterRegistry must not be null");
        this.auditService = Objects.requireNonNull(auditService, "auditService must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.insightRequestsCounter = Counter.builder("xy_sidebar_insight_requests_total").register(meterRegistry);
        this.insightCacheHitsCounter = Counter.builder("xy_sidebar_insight_cache_hits_total").register(meterRegistry);
        this.insightSkippedCounter = Counter.builder("xy_sidebar_insight_skipped_total").register(meterRegistry);
        this.insightFailuresCounter = Counter.builder("xy_sidebar_insight_failures_total").register(meterRegistry);
        this.suggestionsRequestsCounter = Counter.builder("xy_sidebar_suggestions_requests_total").register(meterRegistry);
        this.suggestionsCacheHitsCounter = Counter.builder("xy_sidebar_suggestions_cache_hits_total").register(meterRegistry);
        this.suggestionsSkippedCounter = Counter.builder("xy_sidebar_suggestions_skipped_total").register(meterRegistry);
        this.suggestionsFailuresCounter = Counter.builder("xy_sidebar_suggestions_failures_total").register(meterRegistry);
    }

    @Override
    public void recordRequest(InboxSidebarRefreshSection section) {
        counterFor(section, MetricType.REQUEST).increment();
    }

    @Override
    public void recordCacheHit(String tenantId, String conversationKey, InboxSidebarRefreshSection section, String revisionKey) {
        counterFor(section, MetricType.CACHE_HIT).increment();
        log.info(
            "sidebar generation event tenantId={} conversationKey={} route={} status={} durationMs={} revisionKey={} skipReason={}",
            tenantId,
            conversationKey,
            "cache",
            "cache_hit",
            0,
            revisionKey,
            null
        );
    }

    @Override
    public void recordSkipped(String tenantId, String conversationKey, InboxSidebarRefreshSection section, String revisionKey, String skipReason) {
        counterFor(section, MetricType.SKIPPED).increment();
        log.info(
            "sidebar generation event tenantId={} conversationKey={} route={} status={} durationMs={} revisionKey={} skipReason={}",
            tenantId,
            conversationKey,
            "none",
            "skipped",
            0,
            revisionKey,
            skipReason
        );
    }

    @Override
    public void recordFailure(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String route,
        String revisionKey,
        long durationMs
    ) {
        counterFor(section, MetricType.FAILURE).increment();
        durationTimer(section).record(durationMs, TimeUnit.MILLISECONDS);
        log.info(
            "sidebar generation event tenantId={} conversationKey={} route={} status={} durationMs={} revisionKey={} skipReason={}",
            tenantId,
            conversationKey,
            route,
            "failed",
            durationMs,
            revisionKey,
            null
        );
    }

    @Override
    public void recordCompletion(
        String tenantId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String route,
        String revisionKey,
        long durationMs
    ) {
        durationTimer(section).record(durationMs, TimeUnit.MILLISECONDS);
        log.info(
            "sidebar generation event tenantId={} conversationKey={} route={} status={} durationMs={} revisionKey={} skipReason={}",
            tenantId,
            conversationKey,
            route,
            "ready",
            durationMs,
            revisionKey,
            null
        );
    }

    @Override
    public void auditManualRefresh(
        String tenantId,
        String operatorId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String basedOnRevisionKey,
        long createdAt
    ) {
        auditService.record(
            operatorId,
            "USER",
            AuditAction.UPDATE,
            MANUAL_REFRESH_TARGET_TYPE,
            conversationKey,
            "SUCCESS",
            serializeAuditPayload(tenantId, operatorId, conversationKey, section, basedOnRevisionKey, createdAt),
            null
        );
    }

    private String serializeAuditPayload(
        String tenantId,
        String operatorId,
        String conversationKey,
        InboxSidebarRefreshSection section,
        String basedOnRevisionKey,
        long createdAt
    ) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("tenantId", tenantId);
            payload.put("operatorId", operatorId);
            payload.put("conversationKey", conversationKey);
            payload.put("section", section.name().toLowerCase());
            payload.put("action", "manual_refresh");
            payload.put("basedOnRevisionKey", basedOnRevisionKey);
            payload.put("createdAt", createdAt);
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to serialize sidebar manual refresh audit payload", e);
        }
    }

    private Counter counterFor(InboxSidebarRefreshSection section, MetricType metricType) {
        return switch (section) {
            case INSIGHT -> switch (metricType) {
                case REQUEST -> insightRequestsCounter;
                case CACHE_HIT -> insightCacheHitsCounter;
                case SKIPPED -> insightSkippedCounter;
                case FAILURE -> insightFailuresCounter;
            };
            case SUGGESTIONS -> switch (metricType) {
                case REQUEST -> suggestionsRequestsCounter;
                case CACHE_HIT -> suggestionsCacheHitsCounter;
                case SKIPPED -> suggestionsSkippedCounter;
                case FAILURE -> suggestionsFailuresCounter;
            };
        };
    }

    private Timer durationTimer(InboxSidebarRefreshSection section) {
        return Timer.builder("xy_sidebar_generation_duration_ms")
            .tag("section", section.name().toLowerCase())
            .register(meterRegistry);
    }

    private enum MetricType {
        REQUEST,
        CACHE_HIT,
        SKIPPED,
        FAILURE
    }
}
