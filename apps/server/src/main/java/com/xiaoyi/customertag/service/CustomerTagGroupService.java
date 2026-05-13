package com.xiaoyi.customertag.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.common.util.ValidationUtils;
import com.xiaoyi.customertag.dto.CreateCustomerTagGroupRequest;
import com.xiaoyi.customertag.dto.UpdateCustomerTagGroupRequest;
import com.xiaoyi.customertag.entity.CustomerTagGroup;
import com.xiaoyi.customertag.exception.CustomerTagConflictException;
import com.xiaoyi.customertag.exception.CustomerTagGroupNotFoundException;
import com.xiaoyi.customertag.repository.CustomerTagGroupRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import jakarta.inject.Singleton;

@Singleton
public class CustomerTagGroupService {
    private final CustomerTagGroupRepository customerTagGroupRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public CustomerTagGroupService(CustomerTagGroupRepository customerTagGroupRepository, TenantContextAccessor tenantContextAccessor) {
        this.customerTagGroupRepository = customerTagGroupRepository;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    public CustomerTagGroup create(CreateCustomerTagGroupRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        String name = ValidationUtils.normalizeRequired(request == null ? null : request.getName(), "name不能为空", 64);
        String code = ValidationUtils.normalizeCode(request == null ? null : request.getCode(), 64);
        if (customerTagGroupRepository.existsByTenantIdAndCode(tenantId, code)) {
            throw new CustomerTagConflictException("标签组编码已存在");
        }
        CustomerTagGroup group = new CustomerTagGroup();
        group.setName(name);
        group.setCode(code);
        group.setDescription(ValidationUtils.normalizeNullable(request == null ? null : request.getDescription(), 255));
        group.setEnabled(request != null && request.getEnabled() != null ? request.getEnabled() : true);
        group.setSort(ValidationUtils.normalizeSort(request == null ? null : request.getSort()));
        return customerTagGroupRepository.save(group);
    }

    public CustomerTagGroup update(String groupId, UpdateCustomerTagGroupRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        CustomerTagGroup group = getById(groupId, tenantId);
        group.setName(ValidationUtils.normalizeRequired(request == null ? null : request.getName(), "name不能为空", 64));
        group.setDescription(ValidationUtils.normalizeNullable(request == null ? null : request.getDescription(), 255));
        if (request != null && request.getEnabled() != null) {
            group.setEnabled(request.getEnabled());
        }
        group.setSort(ValidationUtils.normalizeSort(request == null ? null : request.getSort()));
        return customerTagGroupRepository.update(group);
    }

    public CustomerTagGroup detail(String groupId) {
        return getById(groupId, tenantContextAccessor.getRequiredTenantId());
    }

    public Page<CustomerTagGroup> list(Integer page, Integer size, Boolean enabled) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        Pageable pageable = Pageable.from(ValidationUtils.sanitizePage(page), ValidationUtils.sanitizeSize(size, 20, 200));
        if (enabled == null) {
            return customerTagGroupRepository.findByTenantId(tenantId, pageable);
        }
        return customerTagGroupRepository.findByTenantIdAndEnabled(tenantId, enabled, pageable);
    }

    public CustomerTagGroup getById(String groupId, String tenantId) {
        if (groupId == null || groupId.isBlank()) {
            throw new IllegalArgumentException("groupId不能为空");
        }
        return customerTagGroupRepository.findByIdAndTenantId(groupId, tenantId)
            .orElseThrow(() -> new CustomerTagGroupNotFoundException("标签组不存在"));
    }
}
