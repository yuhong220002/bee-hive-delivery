package com.xiaoyi.customertag.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.common.util.ValidationUtils;
import com.xiaoyi.customertag.dto.CreateCustomerTagRequest;
import com.xiaoyi.customertag.dto.UpdateCustomerTagRequest;
import com.xiaoyi.customertag.entity.CustomerTag;
import com.xiaoyi.customertag.entity.CustomerTagGroup;
import com.xiaoyi.customertag.exception.CustomerTagConflictException;
import com.xiaoyi.customertag.exception.CustomerTagNotFoundException;
import com.xiaoyi.customertag.repository.CustomerTagRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class CustomerTagService {
    private final CustomerTagRepository customerTagRepository;
    private final CustomerTagGroupService customerTagGroupService;
    private final TenantContextAccessor tenantContextAccessor;

    public CustomerTagService(
        CustomerTagRepository customerTagRepository,
        CustomerTagGroupService customerTagGroupService,
        TenantContextAccessor tenantContextAccessor
    ) {
        this.customerTagRepository = customerTagRepository;
        this.customerTagGroupService = customerTagGroupService;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    public CustomerTag create(CreateCustomerTagRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        String sourceType = normalizeSourceType(request == null ? null : request.getSourceType());
        String code = ValidationUtils.normalizeCode(request == null ? null : request.getCode(), 64);
        if (customerTagRepository.existsByTenantIdAndSourceTypeAndCode(tenantId, sourceType, code)) {
            throw new CustomerTagConflictException("标签编码已存在");
        }

        String groupId = ValidationUtils.normalizeRequired(request == null ? null : request.getGroupId(), "groupId不能为空", 64);
        CustomerTagGroup group = customerTagGroupService.getById(groupId, tenantId);
        CustomerTag tag = new CustomerTag();
        tag.setGroupId(group.getId());
        tag.setSourceType(sourceType);
        tag.setName(ValidationUtils.normalizeRequired(request == null ? null : request.getName(), "name不能为空", 64));
        tag.setCode(code);
        tag.setDescription(ValidationUtils.normalizeNullable(request == null ? null : request.getDescription(), 255));
        tag.setColor(normalizeColor(request == null ? null : request.getColor()));
        tag.setEnabled(request != null && request.getEnabled() != null ? request.getEnabled() : true);
        tag.setSort(ValidationUtils.normalizeSort(request == null ? null : request.getSort()));
        return customerTagRepository.save(tag);
    }

    public CustomerTag update(String tagId, UpdateCustomerTagRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        CustomerTag tag = getById(tagId, tenantId);
        String groupId = ValidationUtils.normalizeRequired(request == null ? null : request.getGroupId(), "groupId不能为空", 64);
        CustomerTagGroup group = customerTagGroupService.getById(groupId, tenantId);
        tag.setGroupId(group.getId());
        tag.setName(ValidationUtils.normalizeRequired(request == null ? null : request.getName(), "name不能为空", 64));
        tag.setDescription(ValidationUtils.normalizeNullable(request == null ? null : request.getDescription(), 255));
        tag.setColor(normalizeColor(request == null ? null : request.getColor()));
        if (request != null && request.getEnabled() != null) {
            tag.setEnabled(request.getEnabled());
        }
        tag.setSort(ValidationUtils.normalizeSort(request == null ? null : request.getSort()));
        return customerTagRepository.update(tag);
    }

    public CustomerTag detail(String tagId) {
        return getById(tagId, tenantContextAccessor.getRequiredTenantId());
    }

    public Page<CustomerTag> list(Integer page, Integer size, String groupId, Boolean enabled) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        Pageable pageable = Pageable.from(ValidationUtils.sanitizePage(page), ValidationUtils.sanitizeSize(size, 20, 200));
        String normalizedGroupId = ValidationUtils.normalizeNullable(groupId, 64);
        if (normalizedGroupId != null) {
            customerTagGroupService.getById(normalizedGroupId, tenantId);
        }
        return customerTagRepository.search(tenantId, normalizedGroupId, enabled, pageable);
    }

    public List<CustomerTag> findByIds(String tenantId, List<String> tagIds) {
        return customerTagRepository.findByTenantIdAndIdIn(tenantId, tagIds);
    }

    public CustomerTag getById(String tagId, String tenantId) {
        if (tagId == null || tagId.isBlank()) {
            throw new IllegalArgumentException("tagId不能为空");
        }
        return customerTagRepository.findByIdAndTenantId(tagId, tenantId)
            .orElseThrow(() -> new CustomerTagNotFoundException("标签不存在"));
    }

    public CustomerTag findByCode(String tenantId, String sourceType, String code) {
        return customerTagRepository.findByTenantIdAndSourceTypeAndCode(tenantId, sourceType, code)
            .orElseThrow(() -> new CustomerTagNotFoundException("标签不存在"));
    }

    private static String normalizeColor(String value) {
        String color = ValidationUtils.normalizeNullable(value, 16);
        if (color == null) {
            return null;
        }
        if (!color.matches("^#[0-9a-fA-F]{6}$")) {
            throw new IllegalArgumentException("color格式必须为#RRGGBB");
        }
        return color.toUpperCase();
    }

    private static String normalizeSourceType(String sourceType) {
        String value = ValidationUtils.normalizeNullable(sourceType, 32);
        return value == null ? "manual" : value.toLowerCase();
    }
}
