package com.xiaoyi.aimodel.service;

import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.repository.AiModelRepository;
import com.xiaoyi.aimodel.repository.AiProviderAuthRepository;
import com.xiaoyi.aimodel.repository.AiProviderRepository;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.runtime.event.annotation.EventListener;
import io.micronaut.runtime.server.event.ServerStartupEvent;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Singleton
@Slf4j
public class AiConfigLoaderService {
    private final AiProviderRepository providerRepository;
    private final AiProviderAuthRepository providerAuthRepository;
    private final AiModelRepository modelRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AiConfigRegistry configRegistry;

    public AiConfigLoaderService(
        AiProviderRepository providerRepository,
        AiProviderAuthRepository providerAuthRepository,
        AiModelRepository modelRepository,
        TenantContextAccessor tenantContextAccessor,
        AiConfigRegistry configRegistry
    ) {
        this.providerRepository = providerRepository;
        this.providerAuthRepository = providerAuthRepository;
        this.modelRepository = modelRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.configRegistry = configRegistry;
    }

    @EventListener
    public void onStartup(ServerStartupEvent ignored) {
        loadAll();
    }

    public void loadAll() {
        try {
            String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
            List<AiProvider> providers = tenantContextAccessor.withTenantId(
                systemTenant,
                () -> providerRepository.findByTenantIdAndStatus(systemTenant, AiConfigStatus.ENABLED)
            );
            List<AiModel> models = tenantContextAccessor.withTenantId(
                systemTenant,
                () -> modelRepository.findByTenantIdAndStatus(systemTenant, AiConfigStatus.ENABLED)
            );
            List<AiProviderAuth> auths = tenantContextAccessor.withTenantId(
                systemTenant,
                () -> providerAuthRepository.findByTenantIdAndStatus(systemTenant, AiConfigStatus.ENABLED)
            );

            configRegistry.replace(buildSnapshot(providers, models, auths));
            log.info("Loaded ai config snapshot: providers={}, models={}, auths={}", providers.size(), models.size(), auths.size());
        } catch (Exception ex) {
            throw new IllegalStateException("AI配置加载失败", ex);
        }
    }

    public void refreshProviderAuthSlice(String tenantId, String providerCode, AiProviderAuth auth) {
        AiConfigSnapshot current = configRegistry.getSnapshot();
        configRegistry.replace(current.withAuthSlice(tenantId, providerCode, auth));
    }

    private AiConfigSnapshot buildSnapshot(
        List<AiProvider> providers,
        List<AiModel> models,
        List<AiProviderAuth> auths
    ) {
        Map<String, AiProvider> providerMap = new HashMap<>();
        for (AiProvider provider : providers) {
            providerMap.put(provider.getProviderCode(), provider);
        }

        Map<String, AiModel> modelMap = new HashMap<>();
        for (AiModel model : models) {
            modelMap.put(AiConfigSnapshot.modelKey(model.getProviderCode(), model.getModelCode()), model);
        }

        Map<String, Map<String, AiProviderAuth>> authMap = new HashMap<>();
        for (AiProviderAuth auth : auths) {
            authMap.computeIfAbsent(auth.getTenantId(), ignored -> new HashMap<>())
                .put(auth.getProviderCode(), auth);
        }

        Map<String, Map<String, AiProviderAuth>> readonlyAuthMap = new HashMap<>();
        for (Map.Entry<String, Map<String, AiProviderAuth>> entry : authMap.entrySet()) {
            readonlyAuthMap.put(entry.getKey(), Map.copyOf(entry.getValue()));
        }

        return new AiConfigSnapshot(Map.copyOf(providerMap), Map.copyOf(modelMap), Map.copyOf(readonlyAuthMap));
    }
}
