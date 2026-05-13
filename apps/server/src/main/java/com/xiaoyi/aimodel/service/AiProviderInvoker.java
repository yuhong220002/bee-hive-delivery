package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiProviderType;

public interface AiProviderInvoker {
    AiProviderType providerType();

    String invoke(AiProvider provider, AiModel model, String apiKey, AiChatRequest request);
}
