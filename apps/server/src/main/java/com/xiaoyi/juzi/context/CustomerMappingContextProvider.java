package com.xiaoyi.juzi.context;

import com.xiaoyi.juzi.spi.CustomerContextDataProvider;
import jakarta.inject.Singleton;

@Singleton
public class CustomerMappingContextProvider implements CustomerContextDataProvider {
    @Override
    public String provide(String tenantId, String externalUserId, String conversationId) {
        return "customer_mapping_status: unmapped\n"
            + "customer_name: 未知\n"
            + "customer_status: unknown";
    }

    @Override
    public int order() {
        return 10;
    }
}
