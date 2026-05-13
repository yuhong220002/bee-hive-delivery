package com.xiaoyi.integration.fusion.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customertag.entity.CustomerTag;
import com.xiaoyi.customertag.entity.CustomerTagGroup;
import com.xiaoyi.customertag.repository.CustomerTagGroupRepository;
import com.xiaoyi.customertag.repository.CustomerTagRepository;
import com.xiaoyi.integration.common.IntegrationJsonUtils;
import com.xiaoyi.integration.fusion.entity.CustomerTagSourceMapping;
import com.xiaoyi.integration.fusion.repository.CustomerTagSourceMappingRepository;
import com.xiaoyi.integration.staging.entity.RawWeworkTag;
import com.xiaoyi.integration.staging.entity.RawYouzanTag;
import com.xiaoyi.integration.staging.repository.RawWeworkTagRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanTagRepository;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class TagDefinitionFusionService {
    private final TenantContextAccessor tenantContextAccessor;
    private final RawWeworkTagRepository rawWeworkTagRepository;
    private final RawYouzanTagRepository rawYouzanTagRepository;
    private final CustomerTagGroupRepository customerTagGroupRepository;
    private final CustomerTagRepository customerTagRepository;
    private final CustomerTagSourceMappingRepository customerTagSourceMappingRepository;
    private final IntegrationJsonUtils jsonUtils;

    public TagDefinitionFusionService(
        TenantContextAccessor tenantContextAccessor,
        RawWeworkTagRepository rawWeworkTagRepository,
        RawYouzanTagRepository rawYouzanTagRepository,
        CustomerTagGroupRepository customerTagGroupRepository,
        CustomerTagRepository customerTagRepository,
        CustomerTagSourceMappingRepository customerTagSourceMappingRepository,
        IntegrationJsonUtils jsonUtils
    ) {
        this.tenantContextAccessor = tenantContextAccessor;
        this.rawWeworkTagRepository = rawWeworkTagRepository;
        this.rawYouzanTagRepository = rawYouzanTagRepository;
        this.customerTagGroupRepository = customerTagGroupRepository;
        this.customerTagRepository = customerTagRepository;
        this.customerTagSourceMappingRepository = customerTagSourceMappingRepository;
        this.jsonUtils = jsonUtils;
    }

    public int fuse(String sourceType, List<String> rawRecordIds) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        List<?> raws = "wework".equalsIgnoreCase(sourceType)
            ? rawWeworkTagRepository.findByTenantIdAndIdIn(tenantId, rawRecordIds)
            : rawYouzanTagRepository.findByTenantIdAndIdIn(tenantId, rawRecordIds);
        int count = 0;
        for (Object item : raws) {
            if (item instanceof RawWeworkTag rawWeworkTag) {
                process(tenantId, "wework", rawWeworkTag.getSourceConfigId(), rawWeworkTag.getTagType(), rawWeworkTag.getSourceTagId(), rawWeworkTag.getGroupId(), rawWeworkTag.getPayloadJson());
                count++;
            } else if (item instanceof RawYouzanTag rawYouzanTag) {
                process(tenantId, "youzan", rawYouzanTag.getSourceConfigId(), rawYouzanTag.getTagType(), rawYouzanTag.getSourceTagId(), rawYouzanTag.getGroupId(), rawYouzanTag.getPayloadJson());
                count++;
            }
        }
        return count;
    }

    private void process(String tenantId, String sourceType, String sourceConfigId, String tagType, String sourceTagId, String groupId, String payloadJson) {
        JsonNode root = jsonUtils.readTree(payloadJson);
        String resolvedGroupId = "GROUP".equalsIgnoreCase(tagType) ? sourceTagId : groupId;
        CustomerTagGroup group = ensureGroup(tenantId, sourceType, resolvedGroupId, root);
        if ("GROUP".equalsIgnoreCase(tagType)) {
            return;
        }
        String code = sourceType + ":" + sourceTagId;
        CustomerTag tag = customerTagRepository.findByTenantIdAndSourceTypeAndCode(tenantId, sourceType, code).orElseGet(CustomerTag::new);
        tag.setGroupId(group.getId());
        tag.setSourceType(sourceType);
        tag.setCode(code);
        tag.setName(resolveTagName(root, sourceTagId));
        tag.setEnabled(true);
        tag.setSort(0);
        tag = tag.getId() == null ? customerTagRepository.save(tag) : customerTagRepository.update(tag);
        CustomerTagSourceMapping mapping = customerTagSourceMappingRepository
            .findByTenantIdAndSourceTypeAndSourceConfigIdAndSourceTagId(tenantId, sourceType, sourceConfigId, sourceTagId)
            .orElseGet(CustomerTagSourceMapping::new);
        mapping.setSourceType(sourceType);
        mapping.setSourceConfigId(sourceConfigId);
        mapping.setSourceTagId(sourceTagId);
        mapping.setTagId(tag.getId());
        if (mapping.getId() == null) {
            customerTagSourceMappingRepository.save(mapping);
        } else {
            customerTagSourceMappingRepository.update(mapping);
        }
    }

    private CustomerTagGroup ensureGroup(String tenantId, String sourceType, String groupSourceId, JsonNode root) {
        String code = sourceType + ":group:" + (groupSourceId == null ? "default" : groupSourceId);
        CustomerTagGroup group = customerTagGroupRepository.findByTenantIdAndCode(tenantId, code).orElseGet(CustomerTagGroup::new);
        group.setCode(code);
        group.setName(resolveGroupName(root, groupSourceId));
        group.setEnabled(true);
        group.setSort(0);
        return group.getId() == null ? customerTagGroupRepository.save(group) : customerTagGroupRepository.update(group);
    }

    private String resolveGroupName(JsonNode root, String fallback) {
        String name = firstNonBlank(jsonUtils.text(root, "/group_name"), jsonUtils.text(root, "/name"));
        return name == null ? "Group-" + fallback : name;
    }

    private String resolveTagName(JsonNode root, String fallback) {
        String name = firstNonBlank(jsonUtils.text(root, "/name"), jsonUtils.text(root, "/tag_name"));
        return name == null ? "Tag-" + fallback : name;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
