package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiInvokeErrorCode;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.exception.AiInvokeException;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiChatModel;
import io.micronaut.http.HttpStatus;
import jakarta.inject.Singleton;

import java.time.Duration;
import java.util.List;

@Singleton
public class OpenAiCompatibleInvoker implements AiProviderInvoker {
    private static final int DEFAULT_TIMEOUT_SECONDS = 10;
    private static final int DEFAULT_MAX_RETRIES = 2;

    @Override
    public AiProviderType providerType() {
        return AiProviderType.OPENAI_COMPATIBLE;
    }

    @Override
    public String invoke(AiProvider provider, AiModel model, String apiKey, AiChatRequest request) {
        try {
            OpenAiChatModel.OpenAiChatModelBuilder builder = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(model.getModelCode())
                .maxRetries(DEFAULT_MAX_RETRIES)
                .timeout(Duration.ofSeconds(resolveTimeoutSeconds(provider)));

            String baseUrl = provider.getBaseUrl();
            if (baseUrl != null && !baseUrl.isBlank()) {
                builder.baseUrl(baseUrl);
            }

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
                "OpenAI compatible provider invocation failed"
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
}
