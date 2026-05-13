package com.xiaoyi.integration.fusion.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customertag.service.CustomerTagBindingService;
import com.xiaoyi.integration.common.IntegrationJsonUtils;
import com.xiaoyi.integration.fusion.dto.TagBindingReplayResponse;
import com.xiaoyi.integration.fusion.entity.CustomerAssetSourceMapping;
import com.xiaoyi.integration.fusion.entity.CustomerTagSourceMapping;
import com.xiaoyi.integration.fusion.exception.FusionOperationException;
import com.xiaoyi.integration.fusion.repository.CustomerAssetSourceMappingRepository;
import com.xiaoyi.integration.fusion.repository.CustomerTagSourceMappingRepository;
import com.xiaoyi.integration.staging.entity.RawWeworkContact;
import com.xiaoyi.integration.staging.entity.RawYouzanCustomer;
import com.xiaoyi.integration.staging.repository.RawWeworkContactRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanCustomerRepository;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class TagBindingReplayService {
    private final TenantContextAccessor tenantContextAccessor;
    private final RawWeworkContactRepository rawWeworkContactRepository;
    private final RawYouzanCustomerRepository rawYouzanCustomerRepository;
    private final CustomerAssetSourceMappingRepository customerAssetSourceMappingRepository;
    private final CustomerTagSourceMappingRepository customerTagSourceMappingRepository;
    private final CustomerTagBindingService customerTagBindingService;
    private final FusionErrorLogService fusionErrorLogService;
    private final IntegrationJsonUtils jsonUtils;

    public TagBindingReplayService(
        TenantContextAccessor tenantContextAccessor,
        RawWeworkContactRepository rawWeworkContactRepository,
        RawYouzanCustomerRepository rawYouzanCustomerRepository,
        CustomerAssetSourceMappingRepository customerAssetSourceMappingRepository,
        CustomerTagSourceMappingRepository customerTagSourceMappingRepository,
        CustomerTagBindingService customerTagBindingService,
        FusionErrorLogService fusionErrorLogService,
        IntegrationJsonUtils jsonUtils
    ) {
        this.tenantContextAccessor = tenantContextAccessor;
        this.rawWeworkContactRepository = rawWeworkContactRepository;
        this.rawYouzanCustomerRepository = rawYouzanCustomerRepository;
        this.customerAssetSourceMappingRepository = customerAssetSourceMappingRepository;
        this.customerTagSourceMappingRepository = customerTagSourceMappingRepository;
        this.customerTagBindingService = customerTagBindingService;
        this.fusionErrorLogService = fusionErrorLogService;
        this.jsonUtils = jsonUtils;
    }

    public TagBindingReplayResponse replay(String sourceType, String rawRecordId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        if ("wework".equalsIgnoreCase(sourceType)) {
            RawWeworkContact raw = rawWeworkContactRepository.findByIdAndTenantId(rawRecordId, tenantId)
                .orElseThrow(() -> new FusionOperationException("FUSION_RAW_NOT_FOUND", 404, "指定RAW记录不存在"));
            CustomerAssetSourceMapping mapping = customerAssetSourceMappingRepository
                .findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceUserId(tenantId, "wework", raw.getSourceConfigId(), raw.getExternalUserid())
                .orElse(null);
            if (mapping == null) {
                String errorId = fusionErrorLogService.record("wework", "tag", rawRecordId, raw.getExternalUserid(), "USER_NOT_FOUND", "客户尚未融合，无法回放标签").getId();
                throw new FusionOperationException("FUSION_ORDER_ASSET_MISSING", 409, errorId);
            }
            return replayBindings("wework", rawRecordId, mapping.getAssetId(), raw.getSourceConfigId(), jsonUtils.textArray(jsonUtils.readTree(raw.getPayloadJson()), "/external_contact/tag_id"));
        }
        RawYouzanCustomer raw = rawYouzanCustomerRepository.findByIdAndTenantId(rawRecordId, tenantId)
            .orElseThrow(() -> new FusionOperationException("FUSION_RAW_NOT_FOUND", 404, "指定RAW记录不存在"));
        CustomerAssetSourceMapping mapping = customerAssetSourceMappingRepository
            .findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceUserId(tenantId, "youzan", raw.getSourceConfigId(), raw.getYzOpenId())
            .orElse(null);
        if (mapping == null) {
            String errorId = fusionErrorLogService.record("youzan", "tag", rawRecordId, raw.getYzOpenId(), "USER_NOT_FOUND", "客户尚未融合，无法回放标签").getId();
            throw new FusionOperationException("FUSION_ORDER_ASSET_MISSING", 409, errorId);
        }
        return replayBindings("youzan", rawRecordId, mapping.getAssetId(), raw.getSourceConfigId(), extractYouzanLabels(jsonUtils.readTree(raw.getPayloadJson())));
    }

    private TagBindingReplayResponse replayBindings(String sourceType, String rawRecordId, String assetId, String sourceConfigId, List<String> sourceTagIds) {
        int bindingCount = 0;
        for (String sourceTagId : sourceTagIds) {
            CustomerTagSourceMapping tagMapping = customerTagSourceMappingRepository
                .findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceTagId(tenantContextAccessor.getRequiredTenantId(), sourceType, sourceConfigId, sourceTagId)
                .orElse(null);
            if (tagMapping == null) {
                String errorId = fusionErrorLogService.record(sourceType, "tag", rawRecordId, sourceTagId, "FIELD_INVALID", "标签定义不存在，无法回放绑定").getId();
                throw new FusionOperationException("FUSION_TAG_DEFINITION_MISSING", 409, errorId);
            }
            customerTagBindingService.assignTag(assetId, tagMapping.getTagId(), "system", "fusion-replay");
            bindingCount++;
        }
        return new TagBindingReplayResponse(true, bindingCount, null);
    }

    private List<String> extractYouzanLabels(JsonNode root) {
        JsonNode node = root.at("/user/labels");
        if (!node.isArray()) {
            return List.of();
        }
        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        node.forEach(item -> {
            if (item.isTextual()) {
                labels.add(item.asText());
            } else {
                String value = item.path("id").asText(null);
                if (value != null) {
                    labels.add(value);
                }
            }
        });
        return labels;
    }
}
