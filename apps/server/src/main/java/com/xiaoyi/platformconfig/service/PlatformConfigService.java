package com.xiaoyi.platformconfig.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.platformconfig.dto.PlatformConfigCreateRequest;
import com.xiaoyi.platformconfig.dto.PlatformConfigUpdateRequest;
import com.xiaoyi.platformconfig.entity.PlatformConfig;
import com.xiaoyi.platformconfig.exception.PlatformConfigConflictException;
import com.xiaoyi.platformconfig.exception.PlatformConfigNotFoundException;
import com.xiaoyi.platformconfig.repository.PlatformConfigRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class PlatformConfigService {

    private final PlatformConfigRepository configRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public PlatformConfig create(String tenantId, PlatformConfigCreateRequest request) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            if (configRepository.existsByTenantIdAndModuleCodeAndConfigCode(
                    tenantId, request.moduleCode(), request.configCode())) {
                throw new PlatformConfigConflictException(
                    "Config already exists: " + request.moduleCode() + "/" + request.configCode());
            }

            PlatformConfig config = new PlatformConfig();
            config.setModuleCode(request.moduleCode());
            config.setModuleName(request.moduleName());
            config.setConfigCode(request.configCode());
            config.setConfigName(request.configName());
            config.setConfigValue(request.configValue());
            config.setDescription(request.description());

            PlatformConfig saved = configRepository.save(config);
            log.info("Created platform config: tenant={}, module={}, code={}",
                tenantId, request.moduleCode(), request.configCode());
            return saved;
        });
    }

    public List<PlatformConfig> listByModule(String tenantId, String moduleCode) {
        return tenantContextAccessor.withTenantId(tenantId,
            () -> configRepository.findByTenantIdAndModuleCode(tenantId, moduleCode));
    }

    public Optional<PlatformConfig> get(String tenantId, String moduleCode, String configCode) {
        return tenantContextAccessor.withTenantId(tenantId,
            () -> configRepository.findByTenantIdAndModuleCodeAndConfigCode(tenantId, moduleCode, configCode));
    }

    public PlatformConfig update(String tenantId, String moduleCode, String configCode, PlatformConfigUpdateRequest request) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            PlatformConfig config = configRepository
                .findByTenantIdAndModuleCodeAndConfigCode(tenantId, moduleCode, configCode)
                .orElseThrow(() -> new PlatformConfigNotFoundException(
                    "Config not found: " + moduleCode + "/" + configCode));

            if (request.configName() != null) {
                config.setConfigName(request.configName());
            }
            if (request.configValue() != null) {
                config.setConfigValue(request.configValue());
            }
            if (request.description() != null) {
                config.setDescription(request.description());
            }

            PlatformConfig updated = configRepository.update(config);
            log.info("Updated platform config: tenant={}, module={}, code={}",
                tenantId, moduleCode, configCode);
            return updated;
        });
    }

    public void delete(String tenantId, String moduleCode, String configCode) {
        tenantContextAccessor.withTenantId(tenantId, () -> {
            PlatformConfig config = configRepository
                .findByTenantIdAndModuleCodeAndConfigCode(tenantId, moduleCode, configCode)
                .orElseThrow(() -> new PlatformConfigNotFoundException(
                    "Config not found: " + moduleCode + "/" + configCode));

            configRepository.delete(config);
            log.info("Deleted platform config: tenant={}, module={}, code={}",
                tenantId, moduleCode, configCode);
            return null;
        });
    }

    public String getValue(String tenantId, String moduleCode, String configCode) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            PlatformConfig config = configRepository
                .findByTenantIdAndModuleCodeAndConfigCode(tenantId, moduleCode, configCode)
                .orElseThrow(() -> new PlatformConfigNotFoundException(
                    "Config not found: " + moduleCode + "/" + configCode));
            return config.getConfigValue();
        });
    }

    public String getValueOrDefault(String tenantId, String moduleCode, String configCode, String defaultValue) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            Optional<PlatformConfig> configOpt = configRepository
                .findByTenantIdAndModuleCodeAndConfigCode(tenantId, moduleCode, configCode);
            return configOpt.map(PlatformConfig::getConfigValue).orElse(defaultValue);
        });
    }

    public List<PlatformConfig> getModuleConfigs(String tenantId, String moduleCode) {
        return listByModule(tenantId, moduleCode);
    }

    public void setValue(String tenantId, String moduleCode, String configCode, String configValue) {
        tenantContextAccessor.withTenantId(tenantId, () -> {
            PlatformConfig config = configRepository
                .findByTenantIdAndModuleCodeAndConfigCode(tenantId, moduleCode, configCode)
                .orElseThrow(() -> new PlatformConfigNotFoundException(
                    "Config not found: " + moduleCode + "/" + configCode));

            config.setConfigValue(configValue);
            configRepository.update(config);
            log.info("Set platform config value: tenant={}, module={}, code={}",
                tenantId, moduleCode, configCode);
            return null;
        });
    }

    public PlatformConfig upsert(String tenantId, String moduleCode, String moduleName,
                                  String configCode, String configName, String configValue) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            Optional<PlatformConfig> existingOpt = configRepository
                .findByTenantIdAndModuleCodeAndConfigCode(tenantId, moduleCode, configCode);

            if (existingOpt.isPresent()) {
                PlatformConfig config = existingOpt.get();
                config.setConfigName(configName);
                config.setConfigValue(configValue);
                if (moduleName != null) {
                    config.setModuleName(moduleName);
                }
                PlatformConfig updated = configRepository.update(config);
                log.info("Upsert updated platform config: tenant={}, module={}, code={}",
                    tenantId, moduleCode, configCode);
                return updated;
            } else {
                PlatformConfig config = new PlatformConfig();
                config.setModuleCode(moduleCode);
                config.setModuleName(moduleName);
                config.setConfigCode(configCode);
                config.setConfigName(configName);
                config.setConfigValue(configValue);
                PlatformConfig saved = configRepository.save(config);
                log.info("Upsert created platform config: tenant={}, module={}, code={}",
                    tenantId, moduleCode, configCode);
                return saved;
            }
        });
    }

    public PlatformConfig upsert(String tenantId, String moduleCode, String moduleName,
                                  String configCode, String configName, String configValue, String description) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            Optional<PlatformConfig> existingOpt = configRepository
                .findByTenantIdAndModuleCodeAndConfigCode(tenantId, moduleCode, configCode);

            if (existingOpt.isPresent()) {
                PlatformConfig config = existingOpt.get();
                config.setConfigName(configName);
                config.setConfigValue(configValue);
                if (moduleName != null) {
                    config.setModuleName(moduleName);
                }
                if (description != null) {
                    config.setDescription(description);
                }
                PlatformConfig updated = configRepository.update(config);
                log.info("Upsert updated platform config: tenant={}, module={}, code={}",
                    tenantId, moduleCode, configCode);
                return updated;
            } else {
                PlatformConfig config = new PlatformConfig();
                config.setModuleCode(moduleCode);
                config.setModuleName(moduleName);
                config.setConfigCode(configCode);
                config.setConfigName(configName);
                config.setConfigValue(configValue);
                config.setDescription(description);
                PlatformConfig saved = configRepository.save(config);
                log.info("Upsert created platform config: tenant={}, module={}, code={}",
                    tenantId, moduleCode, configCode);
                return saved;
            }
        });
    }
}
