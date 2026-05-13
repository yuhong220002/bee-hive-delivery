package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiInvokeErrorCode;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.exception.AiInvokeException;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.anthropic.AnthropicChatModel;
import io.micronaut.http.HttpStatus;
import jakarta.inject.Singleton;

import java.time.Duration;
import java.util.List;

/**
 * Anthropic 协议调用器，使用 LangChain4j 的 AnthropicChatModel 实现。
 * 支持 Claude 系列模型的调用。
 */
@Singleton
public class AnthropicCompatibleInvoker implements AiProviderInvoker {
    private static final int DEFAULT_TIMEOUT_SECONDS = 10;
    private static final int DEFAULT_MAX_TOKENS = 1024;

    @Override
    public AiProviderType providerType() {
        return AiProviderType.ANTHROPIC_COMPATIBLE;
    }

    @Override
    public String invoke(AiProvider provider, AiModel model, String apiKey, AiChatRequest request) {
        try {
            AnthropicChatModel.AnthropicChatModelBuilder builder = AnthropicChatModel.builder()
                .apiKey(apiKey)
                .modelName(model.getModelCode())
                .maxTokens(resolveMaxTokens(model))
                .timeout(Duration.ofSeconds(resolveTimeoutSeconds(provider)));

            // Anthropic 支持自定义 baseUrl（用于代理或私有部署）
            String baseUrl = provider.getBaseUrl();
            if (baseUrl != null && !baseUrl.isBlank()) {
                builder.baseUrl(baseUrl);
            }

            // 温度参数
            Double temperature = request.temperature();
            if (temperature == null) {
                temperature = model.getTemperatureDefault();
            }
            if (temperature != null) {
                builder.temperature(temperature);
            }

            List<ChatMessage> messages = request.hasMessages()
                ? request.messages()
                : List.of(UserMessage.from(request.prompt()));
            ChatResponse response = builder.build().chat(messages);
            if (response == null || response.aiMessage() == null) {
                return null;
            }
            return response.aiMessage().text();
        } catch (AiInvokeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AiInvokeException(
                AiInvokeErrorCode.PROVIDER_UPSTREAM_ERROR,
                HttpStatus.BAD_GATEWAY,
                "Anthropic provider invocation failed: " + ex.getMessage()
            );
        }
    }

    private int resolveTimeoutSeconds(AiProvider provider) {
        Integer timeout = provider.getTimeoutSeconds();
        if (timeout == null || timeout <= 0) {
            return DEFAULT_TIMEOUT_SECONDS;
        }
        return timeout;
    }

    private int resolveMaxTokens(AiModel model) {
        Integer outputLimit = model.getOutputLimit();
        if (outputLimit == null || outputLimit <= 0) {
            return DEFAULT_MAX_TOKENS;
        }
        return outputLimit;
    }
}
