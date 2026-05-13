package com.xiaoyi.integration.fusion.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiaoyi.customerasset.entity.CustomerAsset;
import com.xiaoyi.customerasset.enums.CustomerAssetStatus;
import com.xiaoyi.customerasset.repository.CustomerAssetRepository;
import com.xiaoyi.integration.common.IntegrationJsonUtils;
import com.xiaoyi.integration.fusion.dto.CustomerFusionResponse;
import com.xiaoyi.integration.fusion.entity.CustomerAssetSourceMapping;
import com.xiaoyi.integration.fusion.exception.FusionOperationException;
import com.xiaoyi.integration.fusion.repository.CustomerAssetSourceMappingRepository;
import com.xiaoyi.integration.staging.entity.RawWeworkContact;
import com.xiaoyi.integration.staging.entity.RawYouzanCustomer;
import com.xiaoyi.integration.staging.enums.ExternalUseridStatus;
import com.xiaoyi.integration.staging.repository.RawWeworkContactRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanCustomerRepository;
import jakarta.inject.Singleton;

import java.util.ArrayList;
import java.util.List;

@Singleton
public class CustomerFusionService {
    private final RawWeworkContactRepository rawWeworkContactRepository;
    private final RawYouzanCustomerRepository rawYouzanCustomerRepository;
    private final CustomerAssetRepository customerAssetRepository;
    private final CustomerAssetSourceMappingRepository mappingRepository;
    private final FusionErrorLogService fusionErrorLogService;
    private final IntegrationJsonUtils jsonUtils;

    public CustomerFusionService(
        RawWeworkContactRepository rawWeworkContactRepository,
        RawYouzanCustomerRepository rawYouzanCustomerRepository,
        CustomerAssetRepository customerAssetRepository,
        CustomerAssetSourceMappingRepository mappingRepository,
        FusionErrorLogService fusionErrorLogService,
        IntegrationJsonUtils jsonUtils
    ) {
        this.rawWeworkContactRepository = rawWeworkContactRepository;
        this.rawYouzanCustomerRepository = rawYouzanCustomerRepository;
        this.customerAssetRepository = customerAssetRepository;
        this.mappingRepository = mappingRepository;
        this.fusionErrorLogService = fusionErrorLogService;
        this.jsonUtils = jsonUtils;
    }

    public CustomerFusionResponse fuse(String tenantId, String sourceType, String rawRecordId) {
        return switch (normalizeSourceType(sourceType)) {
            case "wework" -> fuseWework(tenantId, rawRecordId);
            case "youzan" -> fuseYouzan(tenantId, rawRecordId);
            default -> throw new FusionOperationException("FUSION_RAW_NOT_FOUND", 400, "未知sourceType");
        };
    }

    private CustomerFusionResponse fuseWework(String tenantId, String rawRecordId) {
        RawWeworkContact raw = rawWeworkContactRepository.findByIdAndTenantId(rawRecordId, tenantId)
            .orElseThrow(() -> new FusionOperationException("FUSION_RAW_NOT_FOUND", 404, "指定RAW记录不存在"));
        if (raw.getExternalUserid() == null || raw.getExternalUserid().isBlank()) {
            FusionOperationException exception = new FusionOperationException("FUSION_RAW_NOT_FOUND", 400, "企微客户external_userid缺失");
            recordError("wework", "customer", rawRecordId, raw.getExternalUserid(), "FIELD_INVALID", exception.getMessage());
            throw exception;
        }
        CustomerAssetSourceMapping mapping = mappingRepository.findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceUserId(tenantId, "wework", raw.getSourceConfigId(), raw.getExternalUserid()).orElse(null);
        CustomerAsset asset = mapping == null ? newCustomerAsset() : customerAssetRepository.findByIdAndTenantId(mapping.getAssetId(), tenantId).orElseGet(this::newCustomerAsset);
        List<String> mergedFields = mergeFromWework(asset, jsonUtils.readTree(raw.getPayloadJson()));
        asset = saveAsset(asset);
        boolean mappingCreated = mapping == null;
        if (mapping == null) {
            mapping = new CustomerAssetSourceMapping();
            mapping.setSourceType("wework");
            mapping.setSourceConfigId(raw.getSourceConfigId());
            mapping.setSourceUserId(raw.getExternalUserid());
            mapping.setAssetId(asset.getId());
            mappingRepository.save(mapping);
        }
        return new CustomerFusionResponse(true, asset.getId(), mappingCreated, mergedFields, null);
    }

    private CustomerFusionResponse fuseYouzan(String tenantId, String rawRecordId) {
        RawYouzanCustomer raw = rawYouzanCustomerRepository.findByIdAndTenantId(rawRecordId, tenantId)
            .orElseThrow(() -> new FusionOperationException("FUSION_RAW_NOT_FOUND", 404, "指定RAW记录不存在"));
        if (raw.getYzOpenId() == null || raw.getYzOpenId().isBlank()) {
            FusionOperationException exception = new FusionOperationException("FUSION_RAW_NOT_FOUND", 400, "有赞客户yz_open_id缺失");
            recordError("youzan", "customer", rawRecordId, raw.getYzOpenId(), "FIELD_INVALID", exception.getMessage());
            throw exception;
        }
        if (raw.getExternalUseridStatus() == ExternalUseridStatus.PENDING || raw.getExternalUseridStatus() == ExternalUseridStatus.FAILED) {
            FusionOperationException exception = new FusionOperationException("FUSION_SOURCE_NOT_READY", 409, "有赞客户关联企微 external_userid 未就绪");
            recordError("youzan", "customer", rawRecordId, raw.getYzOpenId(), "FIELD_INVALID", exception.getMessage());
            throw exception;
        }
        CustomerAssetSourceMapping mapping = mappingRepository.findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceUserId(tenantId, "youzan", raw.getSourceConfigId(), raw.getYzOpenId()).orElse(null);
        boolean mappingCreated = false;
        CustomerAsset asset;
        if (mapping != null) {
            asset = customerAssetRepository.findByIdAndTenantId(mapping.getAssetId(), tenantId).orElseGet(this::newCustomerAsset);
        } else if (raw.getExternalUserid() != null && raw.getExternalUseridStatus() == ExternalUseridStatus.SUCCESS) {
            CustomerAssetSourceMapping weworkMapping = mappingRepository.findByTenantIdAndSourceTypeAndSourceUserId(tenantId, "wework", raw.getExternalUserid()).orElse(null);
            asset = weworkMapping == null ? newCustomerAsset() : customerAssetRepository.findByIdAndTenantId(weworkMapping.getAssetId(), tenantId).orElseGet(this::newCustomerAsset);
        } else {
            asset = newCustomerAsset();
        }
        List<String> mergedFields = mergeFromYouzan(asset, jsonUtils.readTree(raw.getPayloadJson()));
        asset = saveAsset(asset);
        if (mapping == null) {
            CustomerAssetSourceMapping newMapping = new CustomerAssetSourceMapping();
            newMapping.setSourceType("youzan");
            newMapping.setSourceConfigId(raw.getSourceConfigId());
            newMapping.setSourceUserId(raw.getYzOpenId());
            newMapping.setAssetId(asset.getId());
            mappingRepository.save(newMapping);
            mappingCreated = true;
        }
        return new CustomerFusionResponse(true, asset.getId(), mappingCreated, mergedFields, null);
    }

    private CustomerAsset newCustomerAsset() {
        CustomerAsset asset = new CustomerAsset();
        asset.setStatus(CustomerAssetStatus.ENABLED);
        return asset;
    }

    private CustomerAsset saveAsset(CustomerAsset asset) {
        if (asset.getDisplayName() == null || asset.getDisplayName().isBlank()) {
            asset.setDisplayName("未命名客户");
        }
        if (asset.getId() == null) {
            return customerAssetRepository.save(asset);
        }
        return customerAssetRepository.update(asset);
    }

    private List<String> mergeFromWework(CustomerAsset asset, JsonNode root) {
        List<String> merged = new ArrayList<>();
        setIfHasValue(asset, jsonUtils.text(root, "/external_contact/name"), asset.getDisplayName(), asset::setDisplayName, merged, "display_name");
        if (asset.getMobile() == null || asset.getMobile().isBlank()) {
            setIfHasValue(asset, jsonUtils.text(root, "/external_contact/mobile"), asset.getMobile(), asset::setMobile, merged, "mobile");
        }
        setIfHasValue(asset, jsonUtils.text(root, "/external_contact/avatar"), asset.getAvatar(), asset::setAvatar, merged, "avatar");
        if (asset.getGender() == null) {
            Integer gender = jsonUtils.integer(root, "/external_contact/gender");
            if (gender != null) {
                asset.setGender(gender);
                merged.add("gender");
            }
        }
        setIfHasValue(asset, jsonUtils.text(root, "/external_contact/corp_name"), asset.getCompany(), asset::setCompany, merged, "company");
        if (asset.getRemark() == null || asset.getRemark().isBlank()) {
            setIfHasValue(asset, jsonUtils.text(root, "/follow_user/0/remark"), asset.getRemark(), asset::setRemark, merged, "remark");
        }
        return merged;
    }

    private List<String> mergeFromYouzan(CustomerAsset asset, JsonNode root) {
        List<String> merged = new ArrayList<>();
        if (asset.getDisplayName() == null || asset.getDisplayName().isBlank()) {
            setIfHasValue(asset, jsonUtils.text(root, "/user/nick_name"), asset.getDisplayName(), asset::setDisplayName, merged, "display_name");
        }
        if (asset.getMobile() == null || asset.getMobile().isBlank()) {
            setIfHasValue(asset, jsonUtils.text(root, "/user/mobile"), asset.getMobile(), asset::setMobile, merged, "mobile");
        }
        if (asset.getEmail() == null || asset.getEmail().isBlank()) {
            setIfHasValue(asset, jsonUtils.text(root, "/user/email"), asset.getEmail(), asset::setEmail, merged, "email");
        }
        return merged;
    }

    private void setIfHasValue(CustomerAsset asset, String candidate, String currentValue, java.util.function.Consumer<String> setter, List<String> merged, String field) {
        if (candidate != null && !candidate.isBlank() && (currentValue == null || currentValue.isBlank())) {
            setter.accept(candidate);
            merged.add(field);
        }
    }

    private String recordError(String sourceType, String resourceType, String rawRecordId, String sourceRecordId, String errorType, String message) {
        return fusionErrorLogService.record(sourceType, resourceType, rawRecordId, sourceRecordId == null ? "UNKNOWN" : sourceRecordId, errorType, message).getId();
    }

    private String normalizeSourceType(String sourceType) {
        return sourceType == null ? "" : sourceType.trim().toLowerCase();
    }
}
