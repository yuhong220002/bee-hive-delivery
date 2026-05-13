package com.xiaoyi.juzi.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.exception.JuziWecomAccountBindingNotFoundException;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class JuziWecomAccountBindingService {
    private final JuziWecomAccountBindingRepository juziWecomAccountBindingRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final JuziWecomAccountBindingCache juziWecomAccountBindingCache;
    private final JuziManagedBotDirectoryService juziManagedBotDirectoryService;

    @Transactional
    public JuziWecomAccountBinding createOrUpdateBinding(
        String tenantId,
        String tokenValue,
        String imBotId,
        String botWxId,
        String wecomUserId,
        String botNickName,
        String remark,
        LocalDateTime expiresAt
    ) {
        String normalizedToken = normalizeToken(tokenValue);
        String normalizedBotId = normalizeBotId(imBotId);
        Optional<JuziWecomAccountBinding> existing = tenantContextAccessor.withTenantId(tenantId, () ->
            juziWecomAccountBindingRepository.findByTenantIdAndImBotId(tenantId, normalizedBotId)
        );
        String previousBotId = existing.map(JuziWecomAccountBinding::getImBotId).orElse(null);

        JuziWecomAccountBinding binding = existing.orElseGet(JuziWecomAccountBinding::new);
        binding.setTokenValue(normalizedToken);
        binding.setImBotId(normalizedBotId);
        binding.setBotWxId(normalizeOptional(botWxId));
        binding.setWecomUserId(normalizeOptional(wecomUserId));
        binding.setBotNickName(normalizeOptional(botNickName));
        binding.setRemark(normalizeOptional(remark));
        binding.setExpiresAt(expiresAt);
        binding.setStatus(resolveStatus(expiresAt, JuziWecomAccountBinding.AccountStatus.ACTIVE));

        JuziWecomAccountBinding saved = tenantContextAccessor.withTenantId(tenantId, () -> {
            if (binding.getId() == null) {
                return juziWecomAccountBindingRepository.save(binding);
            }
            return juziWecomAccountBindingRepository.update(binding);
        });

        invalidateCacheForBinding(tenantId, previousBotId);
        invalidateCacheForBinding(tenantId, saved.getImBotId());
        return saved;
    }

    public Optional<BindingTarget> resolveBinding(String tenantId, String imBotId) {
        String normalizedTenantId = normalizeTenantId(tenantId);
        String normalizedBotId = normalizeBotId(imBotId);

        Optional<BindingTarget> cached = juziWecomAccountBindingCache.getBinding(normalizedTenantId, normalizedBotId);
        if (cached.isPresent()) {
            BindingTarget bindingTarget = cached.get();
            JuziWecomAccountBinding.AccountStatus effective = resolveStatus(bindingTarget.expiresAt(), bindingTarget.status());
            if (effective != JuziWecomAccountBinding.AccountStatus.ACTIVE) {
                juziWecomAccountBindingCache.invalidateBinding(normalizedTenantId, normalizedBotId);
                log.warn("juzi binding cache expired tenantId={} botId={} bindingId={}", normalizedTenantId, normalizedBotId, bindingTarget.bindingId());
                return Optional.empty();
            }
            return cached;
        }

        Optional<JuziWecomAccountBinding> binding = tenantContextAccessor.withTenantId(
            normalizedTenantId,
            () -> juziWecomAccountBindingRepository.findByTenantIdAndImBotId(normalizedTenantId, normalizedBotId)
        );
        if (binding.isEmpty()) {
            log.warn("juzi binding not found tenantId={} botId={}", normalizedTenantId, normalizedBotId);
            return Optional.empty();
        }

        JuziWecomAccountBinding resolved = binding.get();
        JuziWecomAccountBinding.AccountStatus effective = resolveStatus(resolved.getExpiresAt(), resolved.getStatus());
        if (effective != JuziWecomAccountBinding.AccountStatus.ACTIVE) {
            return Optional.empty();
        }
        BindingTarget bindingTarget = new BindingTarget(
            resolved.getId(),
            normalizedTenantId,
            resolved.getImBotId(),
            resolved.getBotWxId(),
            resolved.getWecomUserId(),
            resolved.getBotNickName(),
            resolved.getTokenValue(),
            resolved.getExpiresAt(),
            resolved.getStatus()
        );
        juziWecomAccountBindingCache.putBinding(normalizedTenantId, normalizedBotId, bindingTarget);
        return Optional.of(bindingTarget);
    }

    public Optional<BindingTarget> resolveBindingByBotId(String imBotId) {
        String normalizedBotId = normalizeBotId(imBotId);
        Optional<JuziWecomAccountBinding> binding = tenantContextAccessor.withTenantId(
            TenantConstants.SYSTEM_TENANT_ID,
            () -> juziWecomAccountBindingRepository.findAnyByImBotId(normalizedBotId)
        );
        if (binding.isEmpty()) {
            log.warn("juzi binding not found by botId={} tenantLookup=miss", normalizedBotId);
            return Optional.empty();
        }

        JuziWecomAccountBinding resolved = binding.get();
        JuziWecomAccountBinding.AccountStatus effective = resolveStatus(resolved.getExpiresAt(), resolved.getStatus());
        if (effective != JuziWecomAccountBinding.AccountStatus.ACTIVE) {
            log.warn(
                "juzi binding inactive by botId={} tenantId={} status={}",
                normalizedBotId,
                resolved.getTenantId(),
                effective
            );
            return Optional.empty();
        }

        BindingTarget bindingTarget = new BindingTarget(
            resolved.getId(),
            resolved.getTenantId(),
            resolved.getImBotId(),
            resolved.getBotWxId(),
            resolved.getWecomUserId(),
            resolved.getBotNickName(),
            resolved.getTokenValue(),
            resolved.getExpiresAt(),
            resolved.getStatus()
        );
        juziWecomAccountBindingCache.putBinding(bindingTarget.tenantId(), normalizedBotId, bindingTarget);
        return Optional.of(bindingTarget);
    }

    public Optional<BindingTarget> resolveBindingByTokenValue(String tokenValue) {
        String normalizedToken = normalizeToken(tokenValue);
        Optional<JuziWecomAccountBinding> binding = tenantContextAccessor.withTenantId(
            TenantConstants.SYSTEM_TENANT_ID,
            () -> juziWecomAccountBindingRepository.findAnyByTokenValue(normalizedToken)
        );
        if (binding.isEmpty()) {
            log.warn("juzi binding not found by token");
            return Optional.empty();
        }

        JuziWecomAccountBinding resolved = binding.get();
        JuziWecomAccountBinding.AccountStatus effective = resolveStatus(resolved.getExpiresAt(), resolved.getStatus());
        if (effective != JuziWecomAccountBinding.AccountStatus.ACTIVE) {
            return Optional.empty();
        }

        BindingTarget bindingTarget = new BindingTarget(
            resolved.getId(),
            resolved.getTenantId(),
            resolved.getImBotId(),
            resolved.getBotWxId(),
            resolved.getWecomUserId(),
            resolved.getBotNickName(),
            resolved.getTokenValue(),
            resolved.getExpiresAt(),
            resolved.getStatus()
        );
        if (bindingTarget.imBotId() != null) {
            juziWecomAccountBindingCache.putBinding(bindingTarget.tenantId(), bindingTarget.imBotId(), bindingTarget);
        }
        return Optional.of(bindingTarget);
    }

    public Optional<String> getTokenForTenant(String tenantId) {
        Optional<String> cached = juziWecomAccountBindingCache.getSendToken(tenantId);
        if (cached.isPresent()) {
            Optional<JuziWecomAccountBinding> cachedBinding = tenantContextAccessor.withTenantId(
                tenantId,
                () -> juziWecomAccountBindingRepository.findByTenantIdOrderByUpdatedTimeDesc(tenantId).stream()
                    .filter(binding -> cached.get().equals(binding.getTokenValue()))
                    .findFirst()
            );
            if (cachedBinding.isEmpty()) {
                juziWecomAccountBindingCache.invalidateSendToken(tenantId);
                log.warn("juzi send token cache stale tenantId={} token={} reason=binding-missing", tenantId, cached.get());
                return Optional.empty();
            }
            JuziWecomAccountBinding.AccountStatus effective = resolveStatus(
                cachedBinding.get().getExpiresAt(),
                cachedBinding.get().getStatus()
            );
            if (effective != JuziWecomAccountBinding.AccountStatus.ACTIVE) {
                juziWecomAccountBindingCache.invalidateSendToken(tenantId);
                log.warn("juzi send token cache expired tenantId={} token={}", tenantId, cached.get());
                return Optional.empty();
            }
            log.info(
                "juzi send token cache hit tenantId={} token={}",
                tenantId,
                cached.get()
            );
            return cached;
        }
        log.info("juzi send token cache miss tenantId={}", tenantId);

        List<JuziWecomAccountBinding> bindings = tenantContextAccessor.withTenantId(
            tenantId,
            () -> juziWecomAccountBindingRepository.findActiveByTenantId(tenantId)
        );
        List<JuziWecomAccountBinding> usable = new ArrayList<>();
        for (JuziWecomAccountBinding binding : bindings) {
            JuziWecomAccountBinding.AccountStatus effective = resolveStatus(binding.getExpiresAt(), binding.getStatus());
            if (effective == JuziWecomAccountBinding.AccountStatus.ACTIVE) {
                usable.add(binding);
            }
        }
        if (usable.isEmpty()) {
            log.warn("juzi send token not found tenantId={} usableCount=0", tenantId);
            return Optional.empty();
        }
        String token = usable.get(0).getTokenValue();
        juziWecomAccountBindingCache.putSendToken(tenantId, token);
        log.info("juzi send token selected tenantId={} token={} usableCount={}", tenantId, token, usable.size());
        return Optional.of(token);
    }

    public List<JuziWecomAccountBinding> listByTenant(String tenantId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> juziWecomAccountBindingRepository.findByTenantIdOrderByUpdatedTimeDesc(tenantId));
    }

    public List<DashboardAccount> listDashboardAccounts(String tenantId) {
        List<JuziWecomAccountBinding> bindings = listByTenant(tenantId);
        if (bindings.isEmpty()) {
            return List.of();
        }

        List<String> tokens = bindings.stream()
            .map(JuziWecomAccountBinding::getTokenValue)
            .filter(token -> token != null && !token.isBlank())
            .distinct()
            .toList();

        java.util.Map<String, JuziManagedBotDirectoryService.ManagedBot> botDirectory = new java.util.HashMap<>();
        for (String token : tokens) {
            botDirectory.putAll(juziManagedBotDirectoryService.listBotsByToken(token));
        }

        return bindings.stream()
            .map(binding -> new DashboardAccount(binding, botDirectory.get(binding.getImBotId())))
            .toList();
    }

    @Transactional
    public JuziWecomAccountBinding updateStatus(String tenantId, String id, JuziWecomAccountBinding.AccountStatus status) {
        JuziWecomAccountBinding binding = tenantContextAccessor.withTenantId(tenantId, () ->
            juziWecomAccountBindingRepository.findById(id).orElseThrow(() -> new JuziWecomAccountBindingNotFoundException("句子企微账号绑定不存在"))
        );
        JuziWecomAccountBinding.AccountStatus targetStatus = status;
        if (targetStatus == JuziWecomAccountBinding.AccountStatus.ACTIVE) {
            targetStatus = resolveStatus(binding.getExpiresAt(), JuziWecomAccountBinding.AccountStatus.ACTIVE);
        }
        binding.setStatus(targetStatus);
        JuziWecomAccountBinding updated = tenantContextAccessor.withTenantId(tenantId, () -> juziWecomAccountBindingRepository.update(binding));
        invalidateCacheForBinding(tenantId, updated.getImBotId());
        return updated;
    }

    @Transactional
    public JuziWecomAccountBinding updateExpiresAt(String tenantId, String id, LocalDateTime expiresAt) {
        JuziWecomAccountBinding binding = tenantContextAccessor.withTenantId(tenantId, () ->
            juziWecomAccountBindingRepository.findById(id).orElseThrow(() -> new JuziWecomAccountBindingNotFoundException("句子企微账号绑定不存在"))
        );
        binding.setExpiresAt(expiresAt);
        binding.setStatus(resolveStatus(expiresAt, binding.getStatus()));
        JuziWecomAccountBinding updated = tenantContextAccessor.withTenantId(tenantId, () -> juziWecomAccountBindingRepository.update(binding));
        invalidateCacheForBinding(tenantId, updated.getImBotId());
        return updated;
    }

    @Transactional
    public void bindTokenForBot(String tenantId, String imBotId, String tokenValue, String botName) {
        createOrUpdateBinding(tenantId, tokenValue, imBotId, null, null, null, botName == null ? null : ("bot:" + botName), null);
    }

    private void invalidateCacheForBinding(String tenantId, String imBotId) {
        juziWecomAccountBindingCache.invalidateBinding(tenantId, imBotId);
        juziWecomAccountBindingCache.invalidateSendToken(tenantId);
    }

    private JuziWecomAccountBinding.AccountStatus resolveStatus(LocalDateTime expiresAt, JuziWecomAccountBinding.AccountStatus current) {
        if (current == JuziWecomAccountBinding.AccountStatus.DISABLED) {
            return current;
        }
        if (expiresAt != null && !expiresAt.isAfter(LocalDateTime.now())) {
            return JuziWecomAccountBinding.AccountStatus.EXPIRED;
        }
        return JuziWecomAccountBinding.AccountStatus.ACTIVE;
    }

    private String normalizeToken(String tokenValue) {
        if (tokenValue == null || tokenValue.isBlank()) {
            throw new IllegalArgumentException("token不能为空");
        }
        return tokenValue.trim();
    }

    private String normalizeBotId(String imBotId) {
        if (imBotId == null || imBotId.isBlank()) {
            throw new IllegalArgumentException("botId不能为空");
        }
        return imBotId.trim();
    }

    private String normalizeTenantId(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId不能为空");
        }
        return tenantId.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public record BindingTarget(
        String bindingId,
        String tenantId,
        String imBotId,
        String botWxId,
        String wecomUserId,
        String botNickName,
        String tokenValue,
        LocalDateTime expiresAt,
        JuziWecomAccountBinding.AccountStatus status
    ) {
    }

    public record DashboardAccount(
        JuziWecomAccountBinding binding,
        JuziManagedBotDirectoryService.ManagedBot managedBot
    ) {
    }
}
