package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.dto.AiInvokeRequest;
import com.xiaoyi.aimodel.dto.AiInvokeResponse;
import com.xiaoyi.aimodel.dto.AiUsageMetadata;
import com.xiaoyi.aimodel.enums.AiInvokeErrorCode;
import com.xiaoyi.aimodel.exception.AiInvokeException;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import dev.langchain4j.data.message.AiMessage;
import io.micronaut.http.HttpStatus;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.inject.Singleton;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;

import java.util.List;
import java.util.Map;

@Singleton
public class AiInvokeService {
    private final AiModelResolverService resolverService;
    private final AiProviderAuthService providerAuthService;
    private final AiInvocationAdapter invocationAdapter;
    private final AuditService auditService;
    private final Counter callCounter;
    private final Counter failCounter;
    private final Timer latencyTimer;

    public AiInvokeService(
        AiModelResolverService resolverService,
        AiProviderAuthService providerAuthService,
        AiInvocationAdapter invocationAdapter,
        AuditService auditService,
        MeterRegistry meterRegistry
    ) {
        this.resolverService = resolverService;
        this.providerAuthService = providerAuthService;
        this.invocationAdapter = invocationAdapter;
        this.auditService = auditService;
        this.callCounter = Counter.builder("ai_call_total").register(meterRegistry);
        this.failCounter = Counter.builder("ai_call_fail_total").register(meterRegistry);
        this.latencyTimer = Timer.builder("ai_call_latency_ms").register(meterRegistry);
    }

    public AiInvokeResponse invoke(String tenantId, AiInvokeRequest request) {
        return invokeInternal(
            tenantId,
            AiChatRequest.fromPrompt(
                request.providerCode(),
                request.modelCode(),
                request.prompt(),
                request.temperature(),
                request.options()
            )
        );
    }

    public AiInvokeResponse invokeMessages(
        String tenantId,
        String providerCode,
        String modelCode,
        List<ChatMessage> messages,
        Double temperature,
        Map<String, Object> options
    ) {
        return invokeInternal(
            tenantId,
            AiChatRequest.fromMessages(providerCode, modelCode, messages, temperature, options)
        );
    }

    private AiInvokeResponse invokeInternal(String tenantId, AiChatRequest request) {
        callCounter.increment();
        Timer.Sample sample = Timer.start();
        try {
            AiModelResolverService.ResolvedModel resolved = resolverService.resolve(tenantId, request.providerCode(), request.modelCode());
            String apiKey = providerAuthService.getPayload(resolved.auth());
            String content = invocationAdapter.invoke(resolved.provider(), resolved.model(), apiKey, request);
            AiUsageMetadata usage = AiUsageMetadata.unavailable(
                computePromptChars(request),
                content == null ? null : content.length(),
                request.hasMessages() ? request.messages().size() : null
            );
            auditService.record(tenantId, "TENANT", AuditAction.INVOKE, "AI_INVOKE", request.providerCode() + "/" + request.modelCode(), "SUCCESS", null, null);
            return new AiInvokeResponse(resolved.model().getModelCode(), resolved.provider().getProviderCode(), content, usage);
        } catch (AiInvokeException ex) {
            failCounter.increment();
            auditService.record(tenantId, "TENANT", AuditAction.INVOKE, "AI_INVOKE", request.providerCode() + "/" + request.modelCode(), "FAILED", ex.getMessage(), null);
            throw ex;
        } catch (Exception ex) {
            failCounter.increment();
            auditService.record(tenantId, "TENANT", AuditAction.INVOKE, "AI_INVOKE", request.providerCode() + "/" + request.modelCode(), "FAILED", ex.getMessage(), null);
            throw new AiInvokeException(AiInvokeErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "AI invoke failed");
        } finally {
            sample.stop(latencyTimer);
        }
    }

    private Integer computePromptChars(AiChatRequest request) {
        if (request == null) {
            return null;
        }
        if (!request.hasMessages()) {
            return request.prompt() == null ? null : request.prompt().length();
        }
        int total = 0;
        for (ChatMessage message : request.messages()) {
            String text = extractMessageText(message);
            if (text != null) {
                total += text.length();
            }
        }
        return total;
    }

    private String extractMessageText(ChatMessage message) {
        if (message == null) {
            return null;
        }
        return switch (message) {
            case SystemMessage systemMessage -> systemMessage.text();
            case UserMessage userMessage -> userMessage.singleText();
            case AiMessage aiMessage -> aiMessage.text();
            default -> message.toString();
        };
    }
}
