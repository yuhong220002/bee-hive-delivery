package com.xiaoyi.aimodel.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.enums.AiMetadataSource;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderType;
import com.xiaoyi.aimodel.exception.AiExternalSyncException;
import com.xiaoyi.aimodel.repository.AiModelRepository;
import com.xiaoyi.aimodel.repository.AiProviderRepository;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Singleton
public class ExternalSyncMutationService {
    private static final int EXTERNAL_SYNC_TRANSACTION_TIMEOUT_SECONDS = 300;
    private static final Logger LOG = LoggerFactory.getLogger(ExternalSyncMutationService.class);
    private static final int DEFAULT_PROVIDER_TIMEOUT_SECONDS = 10;
    private static final String AUDIT_ACTOR_TYPE_ADMIN = "admin";
    private static final String AUDIT_TARGET_PROVIDER = "ai_provider";
    private static final String AUDIT_TARGET_MODEL = "ai_model";
    private static final String AUDIT_STATUS_SUCCESS = "success";
    private static final String AUDIT_MSG_EXTERNAL_REMOVED = "external source removed, kept local record";

    private final AiProviderRepository providerRepository;
    private final AiModelRepository modelRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public ExternalSyncMutationService(
        AiProviderRepository providerRepository,
        AiModelRepository modelRepository,
        TenantContextAccessor tenantContextAccessor,
        AuditService auditService,
        ObjectMapper objectMapper
    ) {
        this.providerRepository = providerRepository;
        this.modelRepository = modelRepository;
        this.tenantContextAccessor = tenantContextAccessor;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(timeout = EXTERNAL_SYNC_TRANSACTION_TIMEOUT_SECONDS)
    public SyncSummary syncPayload(String actorId, String requestId, String payload) {
        JsonNode root;
        try {
            root = objectMapper.readTree(payload);
        } catch (Exception ex) {
            throw new AiExternalSyncException("外部模型元数据解析失败", ex);
        }
        if (root == null || !root.isObject()) {
            throw new AiExternalSyncException("Models.dev 返回结构非法");
        }

        String systemTenant = TenantConstants.SYSTEM_TENANT_ID;
        return tenantContextAccessor.withTenantId(systemTenant, () -> {
            List<AiProvider> localProviders = providerRepository.findByTenantId(systemTenant);
            List<AiModel> localModels = modelRepository.findByTenantId(systemTenant);

            Map<String, AiProvider> localProviderMap = new HashMap<>();
            for (AiProvider provider : localProviders) {
                localProviderMap.put(provider.getProviderCode(), provider);
            }
            Map<String, AiModel> localModelMap = new HashMap<>();
            for (AiModel model : localModels) {
                localModelMap.put(modelKey(model.getProviderCode(), model.getModelCode()), model);
            }

            Set<String> externalProviderCodes = new HashSet<>();
            Set<String> externalModelKeys = new HashSet<>();
            MutableSyncSummary summary = new MutableSyncSummary();

            root.fields().forEachRemaining(providerEntry -> {
                JsonNode providerNode = providerEntry.getValue();
                String providerCode = textOrNull(providerNode, "id");
                if (providerCode == null || providerCode.isBlank()) {
                    return;
                }
                externalProviderCodes.add(providerCode);

                AiProvider localProvider = localProviderMap.get(providerCode);
                if (localProvider == null) {
                    AiProvider created = buildProvider(providerNode);
                    created.setStatus(AiConfigStatus.DISABLED);
                    created.setSource(AiMetadataSource.MODELS_DEV);
                    providerRepository.save(created);
                    localProviderMap.put(providerCode, created);
                    summary.providersAdded++;
                    auditService.record(actorId, AUDIT_ACTOR_TYPE_ADMIN, AuditAction.CREATE, AUDIT_TARGET_PROVIDER, providerCode, AUDIT_STATUS_SUCCESS, null, requestId);
                } else if (localProvider.getSource() == AiMetadataSource.MANUAL) {
                    summary.providersSkippedManual++;
                } else if (applyProviderMetadataUpdate(localProvider, providerNode)) {
                    providerRepository.update(localProvider);
                    summary.providersUpdated++;
                    auditService.record(actorId, AUDIT_ACTOR_TYPE_ADMIN, AuditAction.UPDATE, AUDIT_TARGET_PROVIDER, providerCode, AUDIT_STATUS_SUCCESS, null, requestId);
                }

                JsonNode modelsNode = providerNode.path("models");
                if (!modelsNode.isObject()) {
                    return;
                }
                modelsNode.fields().forEachRemaining(modelEntry -> {
                    JsonNode modelNode = modelEntry.getValue();
                    String modelCode = textOrNull(modelNode, "id");
                    if (modelCode == null || modelCode.isBlank()) {
                        return;
                    }

                    String key = modelKey(providerCode, modelCode);
                    externalModelKeys.add(key);
                    AiModel localModel = localModelMap.get(key);
                    if (localModel == null) {
                        AiModel created = buildModel(providerCode, modelNode);
                        created.setStatus(AiConfigStatus.DISABLED);
                        created.setSource(AiMetadataSource.MODELS_DEV);
                        modelRepository.save(created);
                        localModelMap.put(key, created);
                        summary.modelsAdded++;
                        auditService.record(actorId, AUDIT_ACTOR_TYPE_ADMIN, AuditAction.CREATE, AUDIT_TARGET_MODEL, modelCode, AUDIT_STATUS_SUCCESS, null, requestId);
                    } else if (localModel.getSource() == AiMetadataSource.MANUAL) {
                        summary.modelsSkippedManual++;
                    } else if (applyModelMetadataUpdate(localModel, modelNode)) {
                        modelRepository.update(localModel);
                        summary.modelsUpdated++;
                        auditService.record(actorId, AUDIT_ACTOR_TYPE_ADMIN, AuditAction.UPDATE, AUDIT_TARGET_MODEL, modelCode, AUDIT_STATUS_SUCCESS, null, requestId);
                    }
                });
            });

            for (AiProvider localProvider : localProviders) {
                if (localProvider.getSource() == AiMetadataSource.MODELS_DEV && !externalProviderCodes.contains(localProvider.getProviderCode())) {
                    summary.providersMissingFromUpstream++;
                    auditService.record(
                        actorId,
                        AUDIT_ACTOR_TYPE_ADMIN,
                        AuditAction.DELETE,
                        AUDIT_TARGET_PROVIDER,
                        localProvider.getProviderCode(),
                        AUDIT_STATUS_SUCCESS,
                        AUDIT_MSG_EXTERNAL_REMOVED,
                        requestId
                    );
                }
            }
            for (AiModel localModel : localModels) {
                if (localModel.getSource() == AiMetadataSource.MODELS_DEV
                    && !externalModelKeys.contains(modelKey(localModel.getProviderCode(), localModel.getModelCode()))) {
                    summary.modelsMissingFromUpstream++;
                    auditService.record(
                        actorId,
                        AUDIT_ACTOR_TYPE_ADMIN,
                        AuditAction.DELETE,
                        AUDIT_TARGET_MODEL,
                        localModel.getModelCode(),
                        AUDIT_STATUS_SUCCESS,
                        AUDIT_MSG_EXTERNAL_REMOVED,
                        requestId
                    );
                }
            }
            return summary.toSyncSummary();
        });
    }

    private AiProvider buildProvider(JsonNode providerNode) {
        AiProvider provider = new AiProvider();
        provider.setProviderCode(textOrNull(providerNode, "id"));
        provider.setProviderType(inferProviderType(provider.getProviderCode(), providerNode.path("env")));
        provider.setBaseUrl(textOrNull(providerNode, "api"));
        provider.setDocUrl(textOrNull(providerNode, "doc"));
        provider.setTimeoutSeconds(DEFAULT_PROVIDER_TIMEOUT_SECONDS);
        provider.setDescription(textOrNull(providerNode, "name"));
        return provider;
    }

    private boolean applyProviderMetadataUpdate(AiProvider target, JsonNode providerNode) {
        boolean changed = false;
        AiProviderType providerType = inferProviderType(target.getProviderCode(), providerNode.path("env"));
        if (!Objects.equals(target.getProviderType(), providerType)) {
            target.setProviderType(providerType);
            changed = true;
        }

        String description = textOrNull(providerNode, "name");
        if (!Objects.equals(target.getDescription(), description)) {
            target.setDescription(description);
            changed = true;
        }

        String docUrl = textOrNull(providerNode, "doc");
        if (!Objects.equals(target.getDocUrl(), docUrl)) {
            target.setDocUrl(docUrl);
            changed = true;
        }

        String baseUrl = textOrNull(providerNode, "api");
        if (!Objects.equals(target.getBaseUrl(), baseUrl)) {
            target.setBaseUrl(baseUrl);
            changed = true;
        }
        return changed;
    }

    private AiModel buildModel(String providerCode, JsonNode modelNode) {
        AiModel model = new AiModel();
        model.setProviderCode(providerCode);
        model.setModelCode(textOrNull(modelNode, "id"));
        model.setModelName(defaultIfBlank(textOrNull(modelNode, "name"), textOrNull(modelNode, "id")));
        model.setCapability(resolveCapability(modelNode.path("modalities").path("output")));
        model.setContextWindow(intOrNull(modelNode.path("limit").path("context")));
        model.setOutputLimit(intOrNull(modelNode.path("limit").path("output")));
        model.setReasoning(boolOrNull(modelNode.path("reasoning")));
        model.setToolCall(boolOrNull(modelNode.path("tool_call")));
        model.setCostInput(decimalOrNull(modelNode.path("cost").path("input")));
        model.setCostOutput(decimalOrNull(modelNode.path("cost").path("output")));
        return model;
    }

    private boolean applyModelMetadataUpdate(AiModel target, JsonNode modelNode) {
        boolean changed = false;

        String modelName = defaultIfBlank(textOrNull(modelNode, "name"), target.getModelCode());
        if (!Objects.equals(target.getModelName(), modelName)) {
            target.setModelName(modelName);
            changed = true;
        }

        String capability = resolveCapability(modelNode.path("modalities").path("output"));
        if (!Objects.equals(target.getCapability(), capability)) {
            target.setCapability(capability);
            changed = true;
        }

        Integer contextWindow = intOrNull(modelNode.path("limit").path("context"));
        if (!Objects.equals(target.getContextWindow(), contextWindow)) {
            target.setContextWindow(contextWindow);
            changed = true;
        }

        Integer outputLimit = intOrNull(modelNode.path("limit").path("output"));
        if (!Objects.equals(target.getOutputLimit(), outputLimit)) {
            target.setOutputLimit(outputLimit);
            changed = true;
        }

        Boolean reasoning = boolOrNull(modelNode.path("reasoning"));
        if (!Objects.equals(target.getReasoning(), reasoning)) {
            target.setReasoning(reasoning);
            changed = true;
        }

        Boolean toolCall = boolOrNull(modelNode.path("tool_call"));
        if (!Objects.equals(target.getToolCall(), toolCall)) {
            target.setToolCall(toolCall);
            changed = true;
        }

        BigDecimal costInput = decimalOrNull(modelNode.path("cost").path("input"));
        if (!Objects.equals(target.getCostInput(), costInput)) {
            target.setCostInput(costInput);
            changed = true;
        }

        BigDecimal costOutput = decimalOrNull(modelNode.path("cost").path("output"));
        if (!Objects.equals(target.getCostOutput(), costOutput)) {
            target.setCostOutput(costOutput);
            changed = true;
        }
        return changed;
    }

    private String resolveCapability(JsonNode outputNode) {
        if (outputNode != null && outputNode.isArray() && !outputNode.isEmpty()) {
            JsonNode first = outputNode.get(0);
            if (first != null && first.isTextual() && !first.asText().isBlank()) {
                return first.asText();
            }
        }
        return "text";
    }

    private Integer intOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.canConvertToInt()) {
            return node.intValue();
        }
        return null;
    }

    private BigDecimal decimalOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.decimalValue();
        }
        return null;
    }

    private Boolean boolOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        return null;
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || !value.isTextual()) {
            return null;
        }
        String text = value.asText().trim();
        return text.isEmpty() ? null : text;
    }

    private String defaultIfBlank(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }

    private String modelKey(String providerCode, String modelCode) {
        return providerCode + "::" + modelCode;
    }

    private AiProviderType inferProviderType(String providerCode, JsonNode envNode) {
        if (envNode != null && envNode.isArray()) {
            for (JsonNode env : envNode) {
                if (env != null && env.isTextual()) {
                    String envText = env.asText("").toUpperCase();
                    if (envText.contains("ANTHROPIC")) {
                        return AiProviderType.ANTHROPIC_COMPATIBLE;
                    }
                    if (envText.contains("GEMINI") || envText.contains("GOOGLE")) {
                        return AiProviderType.GEMINI_COMPATIBLE;
                    }
                    if (envText.contains("OPENAI") || envText.contains("API_KEY")) {
                        return AiProviderType.OPENAI_COMPATIBLE;
                    }
                }
            }
        }
        // 无法精确推断协议类型，回退到 OPENAI_COMPATIBLE
        // 如果该 Provider 实际需要其他协议（如 Mistral、Azure、Bedrock），需要扩展 AiProviderType
        LOG.warn("Provider [{}] 协议类型无法精确推断，回退到 OPENAI_COMPATIBLE。如需支持专用 API，请扩展 AiProviderType", providerCode);
        return AiProviderType.OPENAI_COMPATIBLE;
    }

    public record SyncSummary(
        int providersAdded,
        int providersUpdated,
        int providersMissingFromUpstream,
        int providersSkippedManual,
        int modelsAdded,
        int modelsUpdated,
        int modelsMissingFromUpstream,
        int modelsSkippedManual
    ) {
    }

    private static final class MutableSyncSummary {
        int providersAdded;
        int providersUpdated;
        int providersMissingFromUpstream;
        int providersSkippedManual;
        int modelsAdded;
        int modelsUpdated;
        int modelsMissingFromUpstream;
        int modelsSkippedManual;

        SyncSummary toSyncSummary() {
            return new SyncSummary(
                providersAdded,
                providersUpdated,
                providersMissingFromUpstream,
                providersSkippedManual,
                modelsAdded,
                modelsUpdated,
                modelsMissingFromUpstream,
                modelsSkippedManual
            );
        }
    }
}
