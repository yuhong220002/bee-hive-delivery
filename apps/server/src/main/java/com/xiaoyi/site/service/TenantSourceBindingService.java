package com.xiaoyi.site.service;

import com.xiaoyi.site.entity.TenantSourceBinding;
import com.xiaoyi.site.enums.TenantSourceBindingStatus;
import com.xiaoyi.site.repository.TenantSourceBindingRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
public class TenantSourceBindingService {

    private final TenantSourceBindingRepository tenantSourceBindingRepository;

    public TenantSourceBinding createBinding(String tenantId, String registrationInviteId) {
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId不能为空");
        }
        if (registrationInviteId == null || registrationInviteId.isBlank()) {
            throw new IllegalArgumentException("registrationInviteId不能为空");
        }

        Optional<TenantSourceBinding> existing = tenantSourceBindingRepository.findByRegistrationInviteId(registrationInviteId);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("该来源已完成注册");
        }

        TenantSourceBinding binding = new TenantSourceBinding();
        binding.setTenantId(tenantId);
        binding.setRegistrationInviteId(registrationInviteId);
        binding.setStatus(TenantSourceBindingStatus.ACTIVE);
        binding.setBoundAt(LocalDateTime.now());
        return tenantSourceBindingRepository.save(binding);
    }

    public Optional<TenantSourceBinding> findByTenantId(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return Optional.empty();
        }
        return tenantSourceBindingRepository.findByTenantId(tenantId);
    }

    public Optional<TenantSourceBinding> findByRegistrationInviteId(String registrationInviteId) {
        if (registrationInviteId == null || registrationInviteId.isBlank()) {
            return Optional.empty();
        }
        return tenantSourceBindingRepository.findByRegistrationInviteId(registrationInviteId);
    }
}
