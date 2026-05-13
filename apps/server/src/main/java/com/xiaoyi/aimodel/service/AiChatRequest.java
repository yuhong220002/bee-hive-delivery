package com.xiaoyi.aimodel.service;

import dev.langchain4j.data.message.ChatMessage;

import java.util.List;
import java.util.Map;

public record AiChatRequest(
    String providerCode,
    String modelCode,
    String prompt,
    List<ChatMessage> messages,
    Double temperature,
    Map<String, Object> options
) {
    public static AiChatRequest fromPrompt(
        String providerCode,
        String modelCode,
        String prompt,
        Double temperature,
        Map<String, Object> options
    ) {
        return new AiChatRequest(providerCode, modelCode, prompt, null, temperature, options);
    }

    public static AiChatRequest fromMessages(
        String providerCode,
        String modelCode,
        List<ChatMessage> messages,
        Double temperature,
        Map<String, Object> options
    ) {
        return new AiChatRequest(providerCode, modelCode, null, messages, temperature, options);
    }

    public boolean hasMessages() {
        return messages != null && !messages.isEmpty();
    }
}
