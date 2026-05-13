package com.xiaoyi.juzi.context;

import com.xiaoyi.juzi.spi.CustomerContextDataProvider;
import jakarta.inject.Singleton;

@Singleton
public class OrderContextProvider implements CustomerContextDataProvider {
    @Override
    public String provide(String tenantId, String externalUserId, String conversationId) {
        return "orders_capability: unavailable (订单系统尚未接入)";
    }

    @Override
    public int order() {
        return 30;
    }
}
