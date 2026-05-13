package com.xiaoyi.customerasset.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customerasset.dto.CreateCustomerAssetRequest;
import com.xiaoyi.customerasset.dto.UpdateCustomerAssetRequest;
import com.xiaoyi.customerasset.entity.CustomerAsset;
import com.xiaoyi.customerasset.enums.CustomerAssetStatus;
import com.xiaoyi.customerasset.exception.CustomerAssetNotFoundException;
import com.xiaoyi.customerasset.exception.DuplicateContactException;
import com.xiaoyi.customerasset.exception.InvalidStatusTransitionException;
import com.xiaoyi.customerasset.repository.CustomerAssetRepository;
import io.micronaut.data.model.Page;
import io.micronaut.data.model.Pageable;
import jakarta.inject.Singleton;

import java.util.Locale;

@Singleton
public class CustomerAssetService {
    private final CustomerAssetRepository customerAssetRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public CustomerAssetService(CustomerAssetRepository customerAssetRepository, TenantContextAccessor tenantContextAccessor) {
        this.customerAssetRepository = customerAssetRepository;
        this.tenantContextAccessor = tenantContextAccessor;
    }

    public CustomerAsset create(CreateCustomerAssetRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        String displayName = normalizeRequired(request == null ? null : request.getDisplayName(), "displayName不能为空");
        String mobile = normalizeNullable(request == null ? null : request.getMobile());
        String email = normalizeEmail(request == null ? null : request.getEmail());

        validateAtLeastOneContact(mobile, email);
        ensureContactUnique(tenantId, mobile, email, null);

        CustomerAsset customerAsset = new CustomerAsset();
        customerAsset.setDisplayName(displayName);
        customerAsset.setMobile(mobile);
        customerAsset.setEmail(email);
        customerAsset.setAvatar(normalizeNullable(request == null ? null : request.getAvatar()));
        customerAsset.setGender(request == null ? null : request.getGender());
        customerAsset.setCompany(normalizeNullable(request == null ? null : request.getCompany()));
        customerAsset.setRemark(normalizeNullable(request == null ? null : request.getRemark()));
        customerAsset.setStatus(CustomerAssetStatus.ENABLED);
        return customerAssetRepository.save(customerAsset);
    }

    public CustomerAsset update(String assetId, UpdateCustomerAssetRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        CustomerAsset customerAsset = findActiveById(assetId, tenantId);

        String displayName = normalizeRequired(request == null ? null : request.getDisplayName(), "displayName不能为空");
        String mobile = normalizeNullable(request == null ? null : request.getMobile());
        String email = normalizeEmail(request == null ? null : request.getEmail());

        validateAtLeastOneContact(mobile, email);
        ensureContactUnique(tenantId, mobile, email, customerAsset.getId());

        customerAsset.setDisplayName(displayName);
        customerAsset.setMobile(mobile);
        customerAsset.setEmail(email);
        customerAsset.setAvatar(normalizeNullable(request == null ? null : request.getAvatar()));
        customerAsset.setGender(request == null ? null : request.getGender());
        customerAsset.setCompany(normalizeNullable(request == null ? null : request.getCompany()));
        customerAsset.setRemark(normalizeNullable(request == null ? null : request.getRemark()));
        return customerAssetRepository.update(customerAsset);
    }

    public CustomerAsset getById(String assetId) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        CustomerAsset entity = findById(assetId, tenantId);
        if (entity.getStatus() == CustomerAssetStatus.DELETED) {
            throw new CustomerAssetNotFoundException("客户资产不存在");
        }
        return entity;
    }

    public Page<CustomerAsset> list(Integer page, Integer size, CustomerAssetStatus status, String mobile, String email) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        int pageNo = page == null || page < 0 ? 0 : page;
        int pageSize = size == null || size <= 0 ? 20 : Math.min(size, 200);
        Pageable pageable = Pageable.from(pageNo, pageSize);

        return customerAssetRepository.search(
            tenantId,
            status,
            normalizeNullable(mobile),
            normalizeEmail(email),
            false,
            CustomerAssetStatus.DELETED,
            pageable
        );
    }

    public CustomerAsset updateStatus(String assetId, CustomerAssetStatus targetStatus) {
        if (targetStatus == null) {
            throw new IllegalArgumentException("status不能为空");
        }

        String tenantId = tenantContextAccessor.getRequiredTenantId();
        CustomerAsset entity = findById(assetId, tenantId);

        if (!isValidTransition(entity.getStatus(), targetStatus)) {
            throw new InvalidStatusTransitionException("非法状态迁移: " + entity.getStatus() + " -> " + targetStatus);
        }

        entity.setStatus(targetStatus);
        return customerAssetRepository.update(entity);
    }

    public CustomerAsset requireById(String assetId, String tenantId) {
        return findById(assetId, tenantId);
    }

    private CustomerAsset findActiveById(String assetId, String tenantId) {
        CustomerAsset entity = findById(assetId, tenantId);
        if (entity.getStatus() == CustomerAssetStatus.DELETED) {
            throw new CustomerAssetNotFoundException("客户资产不存在");
        }
        return entity;
    }

    private CustomerAsset findById(String assetId, String tenantId) {
        if (assetId == null || assetId.isBlank()) {
            throw new IllegalArgumentException("assetId不能为空");
        }
        return customerAssetRepository.findByIdAndTenantId(assetId, tenantId)
            .orElseThrow(() -> new CustomerAssetNotFoundException("客户资产不存在"));
    }

    private void ensureContactUnique(String tenantId, String mobile, String email, String currentAssetId) {
        if (mobile != null) {
            customerAssetRepository.findByTenantIdAndMobile(tenantId, mobile).ifPresent(existing -> {
                if (currentAssetId == null || !existing.getId().equals(currentAssetId)) {
                    throw new DuplicateContactException("手机号已存在");
                }
            });
        }

        if (email != null) {
            customerAssetRepository.findByTenantIdAndEmail(tenantId, email).ifPresent(existing -> {
                if (currentAssetId == null || !existing.getId().equals(currentAssetId)) {
                    throw new DuplicateContactException("邮箱已存在");
                }
            });
        }
    }

    private static void validateAtLeastOneContact(String mobile, String email) {
        if (mobile == null && email == null) {
            throw new IllegalArgumentException("mobile和email至少填写一项");
        }
    }

    private static String normalizeRequired(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String normalizeEmail(String value) {
        String normalized = normalizeNullable(value);
        return normalized == null ? null : normalized.toLowerCase(Locale.ROOT);
    }

    private static boolean isValidTransition(CustomerAssetStatus current, CustomerAssetStatus target) {
        if (current == target) {
            return true;
        }
        return switch (current) {
            case ENABLED -> target == CustomerAssetStatus.DISABLED || target == CustomerAssetStatus.DELETED;
            case DISABLED -> target == CustomerAssetStatus.ENABLED || target == CustomerAssetStatus.DELETED;
            case DELETED -> false;
        };
    }
}
