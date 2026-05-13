package com.xiaoyi.juzi.context;

import com.xiaoyi.juzi.spi.CustomerContextDataProvider;
import jakarta.inject.Singleton;

@Singleton
public class TenantPolicyContextProvider implements CustomerContextDataProvider {
    @Override
    public String provide(String tenantId, String externalUserId, String conversationId) {
        return "tenant_policy: 默认策略";
    }

    @Override
    public int order() {
        return 40;
    }
}
