package com.xiaoyi.juzi.context;

import com.xiaoyi.juzi.spi.CustomerContextDataProvider;
import jakarta.inject.Singleton;

@Singleton
public class CustomerTagContextProvider implements CustomerContextDataProvider {
    @Override
    public String provide(String tenantId, String externalUserId, String conversationId) {
        return "customer_tags: 无";
    }

    @Override
    public int order() {
        return 20;
    }
}
