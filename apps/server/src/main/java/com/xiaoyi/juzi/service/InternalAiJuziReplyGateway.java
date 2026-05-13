package com.xiaoyi.juzi.service;

import com.xiaoyi.aimodel.service.AgentExecutionService;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.aimodel.exception.AiInvokeException;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.config.InternalAiProperties;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.spi.JuziReplyGateway;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 内部 AI 回复网关实现
 * <p>
 * 直接调用系统内置的 LLM 调用中枢能力，基于 Agent 配置进行模型调用。
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class InternalAiJuziReplyGateway implements JuziReplyGateway {
    private final InternalAiProperties properties;
    private final JuziWecomAccountBindingRepository juziWecomAccountBindingRepository;
    private final JuziAgentBindingService agentBindingService;
    private final RequestStatusService requestStatusService;
    private final AgentExecutionService agentExecutionService;
    private final ChatMessageService chatMessageService;
    private final AIMessageStorageService aiMessageStorageService;
    private final JuziMessageService juziMessageService;
    private final TenantContextAccessor tenantContextAccessor;
    private final MeterRegistry meterRegistry;

    @Override
    public ReplyResult generateReply(ReplyRequest request) {
        if (request.groupChat()) {
            log.info(
                "internal ai group chat short-circuited tenantId={} conversationId={} messageId={} roomId={}",
                request.tenantId(),
                request.conversationId(),
                request.messageId(),
                request.imRoomId()
            );
            return ReplyResult.unsupported("群聊暂不支持自动回复");
        }

        if (request.content() == null || request.content().isBlank()) {
            return ReplyResult.unsupported("消息内容为空，已跳过处理");
        }

        if (request.messageType() != null && !request.messageType().isSupported()) {
            return ReplyResult.unsupported("暂不支持的消息类型");
        }

        try {
            AgentRoute route = resolveAgentRoute(request.tenantId(), request.imBotId());
            log.info(
                "internal ai reply starting tenantId={} conversationId={} messageId={} agentId={} providerCode={} modelCode={}",
                request.tenantId(),
                request.conversationId(),
                request.messageId(),
                route.agentId(),
                route.providerCode(),
                route.modelCode()
            );

            List<Map<String, String>> history = chatMessageService.getRecentPromptHistory(
                request.conversationId(),
                properties.getDefaultMaxHistoryMessages(),
                request.messageId()
            );

            long startTime = System.currentTimeMillis();
            AgentExecutionService.AgentExecutionResult executionResult = agentExecutionService.execute(
                new AgentExecutionService.AgentExecutionRequest(
                    request.tenantId(),
                    route.agentId(),
                    route.providerCode(),
                    route.modelCode(),
                    request.conversationId(),
                    "JUZI",
                    route.sourceConfigId(),
                    request.userId(),
                    request.content(),
                    request.businessContext(),
                    history
                )
            );
            long duration = System.currentTimeMillis() - startTime;

            String assistantReply = executionResult.replies().isEmpty()
                ? properties.getFallbackErrorMessage()
                : executionResult.replies().getFirst();

            aiMessageStorageService.storeAssistantMessage(
                request.conversationId(),
                request.conversationId(),
                assistantReply,
                executionResult.providerCode() + "/" + executionResult.modelCode(),
                null,
                (double) duration / 1000.0,
                null
            );

            String sendResult;
            if (request.groupChat()) {
                sendResult = juziMessageService.sendGroupMessage(
                    request.imRoomId(),
                    assistantReply,
                    request.juziToken()
                );
            } else {
                if (!requestStatusService.isValid(request.conversationId(), request.tenantId(), request.requestId())) {
                    log.info(
                        "internal ai reply skipped stale request tenantId={} conversationId={} messageId={} requestId={}",
                        request.tenantId(),
                        request.conversationId(),
                        request.messageId(),
                        request.requestId()
                    );
                    return ReplyResult.accepted("请求已失效，已跳过发送");
                }
                JuziWecomAccountBinding binding = requireWecomBinding(request.tenantId(), request.imBotId());
                if (request.externalUserId() == null || request.externalUserId().isBlank()) {
                    throw new IllegalStateException("Juzi 私聊发送缺少 externalUserId");
                }
                if (binding.getWecomUserId() == null || binding.getWecomUserId().isBlank()) {
                    throw new IllegalStateException("Juzi 私聊发送缺少 wecomUserId");
                }
                sendResult = juziMessageService.sendMessageByWecom(
                    binding.getWecomUserId(),
                    request.externalUserId(),
                    assistantReply,
                    request.juziToken()
                );
                requestStatusService.complete(request.conversationId(), request.tenantId(), request.requestId());
            }

            var outboundMessage = chatMessageService.storeOutboundAiMessage(new ChatMessageService.StoreOutboundAiMessageCommand(
                null,
                request.conversationId(),
                request.userId(),
                "AI客服",
                assistantReply,
                System.currentTimeMillis(),
                null
            ));

            log.info(
                "internal ai reply completed tenantId={} conversationId={} messageId={} providerCode={} modelCode={} durationMs={} replyLength={} sendResult={}",
                request.tenantId(),
                request.conversationId(),
                request.messageId(),
                executionResult.providerCode(),
                executionResult.modelCode(),
                duration,
                assistantReply.length(),
                sendResult
            );

            return ReplyResult.success(List.of(assistantReply), outboundMessage);

        } catch (AiInvokeException e) {
            log.error(
                "internal ai invoke failed tenantId={} conversationId={} messageId={} errorCode={} error={}",
                request.tenantId(),
                request.conversationId(),
                request.messageId(),
                e.getErrorCode(),
                e.getMessage()
            );

            // 存储失败消息
            aiMessageStorageService.storeFailedAssistantMessage(
                request.conversationId(),
                request.conversationId(),
                "AI 调用失败: " + e.getMessage()
            );

            // 发送友好的错误提示
            sendFallbackMessage(request);

            return ReplyResult.failure("AI 调用失败: " + e.getMessage());

        } catch (Exception e) {
            log.error(
                "internal ai reply error tenantId={} conversationId={} messageId={} error={}",
                request.tenantId(),
                request.conversationId(),
                request.messageId(),
                e.toString()
            );

            // 存储失败消息
            aiMessageStorageService.storeFailedAssistantMessage(
                request.conversationId(),
                request.conversationId(),
                "处理异常: " + e.getMessage()
            );

            // 发送友好的错误提示
            sendFallbackMessage(request);

            return ReplyResult.failure("处理异常: " + e.getMessage());
        }
    }

    /**
     * 解析 Agent 配置
     */
    private AgentRoute resolveAgentRoute(String tenantId, String imBotId) {
        Optional<JuziWecomAccountBinding> wecomAccountBinding = tenantContextAccessor.withTenantId(
            tenantId,
            () -> juziWecomAccountBindingRepository.findByTenantIdAndImBotId(tenantId, imBotId)
        );

        if (wecomAccountBinding.isPresent()) {
            String bindingId = wecomAccountBinding.get().getId();

            Optional<JuziAgentBinding> agentBinding = tenantContextAccessor.withTenantId(
                tenantId,
                () -> agentBindingService.findEnabledByBindingId(bindingId)
            );

            if (agentBinding.isPresent()) {
                JuziAgentBinding binding = agentBinding.get();
                return new AgentRoute(
                    binding.getAgentId(),
                    binding.getProviderCode(),
                    binding.getModelCode(),
                    wecomAccountBinding.get().getImBotId()
                );
            }
        }

        meterRegistry.counter("juzi_agent_binding_missing_total").increment();
        throw new IllegalStateException("No valid agent binding found");
    }

    /**
     * 发送降级消息
     */
    private void sendFallbackMessage(ReplyRequest request) {
        try {
            String fallbackMessage = properties.getFallbackErrorMessage();
            if (request.groupChat()) {
                juziMessageService.sendGroupMessage(
                    request.imRoomId(),
                    fallbackMessage,
                    request.juziToken()
                );
            } else {
                JuziWecomAccountBinding binding = requireWecomBinding(request.tenantId(), request.imBotId());
                if (request.externalUserId() == null || request.externalUserId().isBlank()) {
                    log.warn(
                        "internal ai fallback skipped tenantId={} conversationId={} reason=missing-external-user-id",
                        request.tenantId(),
                        request.conversationId()
                    );
                    return;
                }
                if (binding.getWecomUserId() == null || binding.getWecomUserId().isBlank()) {
                    log.warn(
                        "internal ai fallback skipped tenantId={} conversationId={} botId={} reason=missing-wecom-user-id",
                        request.tenantId(),
                        request.conversationId(),
                        request.imBotId()
                    );
                    return;
                }
                juziMessageService.sendMessageByWecom(
                    binding.getWecomUserId(),
                    request.externalUserId(),
                    fallbackMessage,
                    request.juziToken()
                );
            }
        } catch (Exception e) {
            log.warn(
                "internal ai fallback message send failed tenantId={} conversationId={} error={}",
                request.tenantId(),
                request.conversationId(),
                e.toString()
            );
        }
    }

    /**
     * Agent 配置
     */
    private record AgentRoute(String agentId, String providerCode, String modelCode, String sourceConfigId) {
    }

    private JuziWecomAccountBinding requireWecomBinding(String tenantId, String imBotId) {
        return tenantContextAccessor.withTenantId(
            tenantId,
            () -> juziWecomAccountBindingRepository.findByTenantIdAndImBotId(tenantId, imBotId)
        ).orElseThrow(() -> new IllegalStateException("Juzi 企微账号绑定不存在"));
    }
}
