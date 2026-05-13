package com.xiaoyi.customertag.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.common.util.ValidationUtils;
import com.xiaoyi.customerasset.exception.CustomerAssetNotFoundException;
import com.xiaoyi.customerasset.service.CustomerAssetService;
import com.xiaoyi.customertag.entity.CustomerTag;
import com.xiaoyi.customertag.entity.CustomerTagBinding;
import com.xiaoyi.customertag.entity.CustomerTagGroup;
import com.xiaoyi.customertag.entity.CustomerTagHistory;
import com.xiaoyi.customertag.enums.CustomerTagHistoryOperation;
import com.xiaoyi.customertag.exception.CustomerTagAssetNotFoundException;
import com.xiaoyi.customertag.exception.CustomerTagBindingNotFoundException;
import com.xiaoyi.customertag.exception.CustomerTagConflictException;
import com.xiaoyi.customertag.exception.CustomerTagNotFoundException;
import com.xiaoyi.customertag.repository.CustomerTagBindingRepository;
import com.xiaoyi.customertag.repository.CustomerTagHistoryRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Singleton
public class CustomerTagBindingService {
    private final CustomerAssetService customerAssetService;
    private final CustomerTagService customerTagService;
    private final CustomerTagGroupService customerTagGroupService;
    private final CustomerTagBindingRepository customerTagBindingRepository;
    private final CustomerTagHistoryRepository customerTagHistoryRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public CustomerTagBindingService(
        CustomerAssetService customerAssetService,
        CustomerTagService customerTagService,
        CustomerTagGroupService customerTagGroupService,
        CustomerTagBindingRepository customerTagBindingRepository,
        CustomerTagHistoryRepository customerTagHistoryRepository,
        TenantContextAccessor tenantContextAccessor
    ) {
        this.customerAssetService = customerAssetService;
        this.customerTagService = customerTagService;
        this.customerTagGroupService = customerTagGroupService;
        this.customerTagBindingRepository = customerTagBindingRepository;
        this.customerTagHistoryRepository = customerTagHistoryRepository;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    @Transactional
    public void assignTag(String assetId, String tagId, String actorId, String reason) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        ensureAssetExists(tenantId, assetId);
        CustomerTag tag = customerTagService.getById(tagId, tenantId);
        if (!tag.isEnabled()) {
            throw new CustomerTagConflictException("标签已禁用，无法打标");
        }
        CustomerTagGroup group = customerTagGroupService.getById(tag.getGroupId(), tenantId);
        if (!group.isEnabled()) {
            throw new CustomerTagConflictException("标签组已禁用，无法打标");
        }
        if (customerTagBindingRepository.findByTenantIdAndAssetIdAndTagId(tenantId, assetId, tagId).isPresent()) {
            return;
        }
        CustomerTagBinding binding = new CustomerTagBinding();
        binding.setAssetId(assetId);
        binding.setTagId(tagId);
        customerTagBindingRepository.save(binding);
        recordHistory(assetId, tagId, CustomerTagHistoryOperation.ASSIGN, actorId, reason);
    }

    @Transactional
    public void unassignTag(String assetId, String tagId, String actorId, String reason) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        ensureAssetExists(tenantId, assetId);
        customerTagService.getById(tagId, tenantId);
        CustomerTagBinding binding = customerTagBindingRepository.findByTenantIdAndAssetIdAndTagId(tenantId, assetId, tagId)
            .orElseThrow(() -> new CustomerTagBindingNotFoundException("客户未绑定该标签"));
        customerTagBindingRepository.delete(binding);
        recordHistory(assetId, tagId, CustomerTagHistoryOperation.UNASSIGN, actorId, reason);
    }

    @Transactional
    public List<CustomerTag> replaceTags(String assetId, List<String> rawTagIds, String actorId, String reason) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        ensureAssetExists(tenantId, assetId);
        Set<String> targetTagIdSet = normalizeTagIdSet(rawTagIds);
        List<CustomerTagBinding> existingBindings = customerTagBindingRepository.findByTenantIdAndAssetId(tenantId, assetId);
        Set<String> existingTagIdSet = existingBindings.stream().map(CustomerTagBinding::getTagId).collect(Collectors.toSet());

        List<CustomerTag> targetTags = new ArrayList<>();
        if (!targetTagIdSet.isEmpty()) {
            targetTags = customerTagService.findByIds(tenantId, new ArrayList<>(targetTagIdSet));
            if (targetTags.size() != targetTagIdSet.size()) {
                throw new CustomerTagNotFoundException("标签不存在");
            }
            for (CustomerTag tag : targetTags) {
                if (!tag.isEnabled()) {
                    throw new CustomerTagConflictException("包含禁用标签，无法打标");
                }
                CustomerTagGroup group = customerTagGroupService.getById(tag.getGroupId(), tenantId);
                if (!group.isEnabled()) {
                    throw new CustomerTagConflictException("包含禁用标签组中的标签，无法打标");
                }
            }
        }

        Set<String> toAdd = new HashSet<>(targetTagIdSet);
        toAdd.removeAll(existingTagIdSet);
        Set<String> toRemove = new HashSet<>(existingTagIdSet);
        toRemove.removeAll(targetTagIdSet);
        Map<String, CustomerTagBinding> existingBindingMap = existingBindings.stream()
            .collect(Collectors.toMap(CustomerTagBinding::getTagId, binding -> binding));

        for (String tagId : toAdd) {
            CustomerTagBinding binding = new CustomerTagBinding();
            binding.setAssetId(assetId);
            binding.setTagId(tagId);
            customerTagBindingRepository.save(binding);
            recordHistory(assetId, tagId, CustomerTagHistoryOperation.ASSIGN, actorId, reason);
        }
        for (String tagId : toRemove) {
            CustomerTagBinding binding = existingBindingMap.get(tagId);
            if (binding != null) {
                customerTagBindingRepository.delete(binding);
                recordHistory(assetId, tagId, CustomerTagHistoryOperation.UNASSIGN, actorId, reason);
            }
        }
        return listAssetTags(assetId);
    }

    public List<CustomerTag> listAssetTags(String assetId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        ensureAssetExists(tenantId, assetId);
        List<CustomerTagBinding> bindings = customerTagBindingRepository.findByTenantIdAndAssetId(tenantId, assetId);
        if (bindings.isEmpty()) {
            return List.of();
        }
        List<String> tagIds = bindings.stream().map(CustomerTagBinding::getTagId).toList();
        return customerTagService.findByIds(tenantId, tagIds).stream()
            .sorted((a, b) -> {
                int sortCompare = Integer.compare(a.getSort(), b.getSort());
                return sortCompare != 0 ? sortCompare : a.getName().compareToIgnoreCase(b.getName());
            })
            .toList();
    }

    public Page<CustomerTagHistory> listHistory(String assetId, Integer page, Integer size) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        ensureAssetExists(tenantId, assetId);
        Pageable pageable = Pageable.from(ValidationUtils.sanitizePage(page), ValidationUtils.sanitizeSize(size, 20, 200));
        return customerTagHistoryRepository.findByTenantIdAndAssetIdOrderByCreatedTimeDesc(tenantId, assetId, pageable);
    }

    private void ensureAssetExists(String tenantId, String assetId) {
        if (assetId == null || assetId.isBlank()) {
            throw new IllegalArgumentException("assetId不能为空");
        }
        try {
            customerAssetService.requireById(assetId, tenantId);
        } catch (CustomerAssetNotFoundException e) {
            throw new CustomerTagAssetNotFoundException("客户资产不存在");
        }
    }

    private void recordHistory(String assetId, String tagId, CustomerTagHistoryOperation operation, String actorId, String reason) {
        CustomerTagHistory history = new CustomerTagHistory();
        history.setAssetId(assetId);
        history.setTagId(tagId);
        history.setOperation(operation);
        history.setActorId(normalizeActorId(actorId));
        history.setReason(normalizeReason(reason));
        customerTagHistoryRepository.save(history);
    }

    private static Set<String> normalizeTagIdSet(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return Set.of();
        }
        Set<String> normalized = new HashSet<>();
        for (String tagId : tagIds) {
            if (tagId == null || tagId.isBlank()) {
                throw new IllegalArgumentException("tagIds包含空值");
            }
            normalized.add(tagId.trim());
        }
        return normalized;
    }

    private static String normalizeActorId(String actorId) {
        if (actorId == null || actorId.isBlank()) {
            throw new IllegalArgumentException("actorId不能为空");
        }
        return actorId.trim();
    }

    private static String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        String trimmed = reason.trim();
        if (trimmed.length() > 255) {
            throw new IllegalArgumentException("reason长度不能超过255字符");
        }
        return trimmed;
    }
}
