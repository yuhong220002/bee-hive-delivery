package com.xiaoyi.juzi;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.JuziManagedBotDirectoryService;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingCache;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JuziWecomAccountBindingServiceTest {
    @Mock
    private JuziWecomAccountBindingRepository juziWecomAccountBindingRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private JuziWecomAccountBindingCache juziWecomAccountBindingCache;
    @Mock
    private JuziManagedBotDirectoryService juziManagedBotDirectoryService;

    private JuziWecomAccountBindingService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(any(), any(Supplier.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            Supplier<Object> supplier = invocation.getArgument(1);
            return supplier.get();
        });
        service = new JuziWecomAccountBindingService(
            juziWecomAccountBindingRepository,
            tenantContextAccessor,
            juziWecomAccountBindingCache,
            juziManagedBotDirectoryService
        );
    }

    @Test
    void resolveBindingReturnsBindingByTenantAndBot() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setId("binding-1");
        binding.setTenantId("tenant-a");
        binding.setImBotId("bot-1");
        binding.setBotWxId("wxid-1");
        binding.setWecomUserId("wecom-1");
        binding.setBotNickName("bot-name-1");
        binding.setTokenValue("token-a");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        when(juziWecomAccountBindingCache.getBinding("tenant-a", "bot-1")).thenReturn(Optional.empty());
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId("tenant-a", "bot-1")).thenReturn(Optional.of(binding));

        Optional<JuziWecomAccountBindingService.BindingTarget> target = service.resolveBinding("tenant-a", "bot-1");

        assertTrue(target.isPresent());
        assertEquals("tenant-a", target.get().tenantId());
        assertEquals("binding-1", target.get().bindingId());
        verify(juziWecomAccountBindingCache).putBinding("tenant-a", "bot-1", target.get());
    }

    @Test
    void resolveBindingByBotIdReturnsTenantAndToken() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setId("binding-1");
        binding.setTenantId("tenant-a");
        binding.setImBotId("bot-1");
        binding.setBotWxId("wxid-1");
        binding.setWecomUserId("wecom-1");
        binding.setBotNickName("bot-name-1");
        binding.setTokenValue("token-a");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        when(juziWecomAccountBindingRepository.findAnyByImBotId("bot-1")).thenReturn(Optional.of(binding));

        Optional<JuziWecomAccountBindingService.BindingTarget> target = service.resolveBindingByBotId("bot-1");

        assertTrue(target.isPresent());
        assertEquals("tenant-a", target.get().tenantId());
        assertEquals("token-a", target.get().tokenValue());
        verify(juziWecomAccountBindingCache).putBinding("tenant-a", "bot-1", target.get());
    }

    @Test
    void getTokenForTenantReadsFromBinding() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setTenantId("tenant-a");
        binding.setTokenValue("tenant-token");
        binding.setImBotId("bot-1");
        binding.setWecomUserId("wecom-1");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        when(juziWecomAccountBindingCache.getSendToken("tenant-a")).thenReturn(Optional.empty());
        when(juziWecomAccountBindingRepository.findActiveByTenantId("tenant-a")).thenReturn(List.of(binding));

        Optional<String> token = service.getTokenForTenant("tenant-a");

        assertTrue(token.isPresent());
        assertEquals("tenant-token", token.get());
        verify(juziWecomAccountBindingCache).putSendToken("tenant-a", "tenant-token");
    }

    @Test
    void resolveBindingUsesCacheWhenPresent() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setTenantId("tenant-a");
        binding.setImBotId("bot-1");
        binding.setTokenValue("token-a");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        JuziWecomAccountBindingService.BindingTarget cached = new JuziWecomAccountBindingService.BindingTarget(
            "binding-1",
            "tenant-a",
            "bot-1",
            "wxid-1",
            "wecom-1",
            "bot-name-1",
            "token-a",
            null,
            JuziWecomAccountBinding.AccountStatus.ACTIVE
        );
        when(juziWecomAccountBindingCache.getBinding("tenant-a", "bot-1")).thenReturn(Optional.of(cached));

        Optional<JuziWecomAccountBindingService.BindingTarget> target = service.resolveBinding("tenant-a", "bot-1");

        assertTrue(target.isPresent());
        assertEquals("tenant-a", target.get().tenantId());
        verify(juziWecomAccountBindingRepository, times(0)).findByTenantIdAndImBotId(any(), any());
    }

    @Test
    void getTokenForTenantUsesCacheWhenPresent() {
        JuziWecomAccountBinding cachedBinding = new JuziWecomAccountBinding();
        cachedBinding.setTenantId("tenant-a");
        cachedBinding.setTokenValue("cached-token");
        cachedBinding.setWecomUserId("wecom-1");
        cachedBinding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        when(juziWecomAccountBindingCache.getSendToken("tenant-a")).thenReturn(Optional.of("cached-token"));
        when(juziWecomAccountBindingRepository.findByTenantIdOrderByUpdatedTimeDesc("tenant-a"))
            .thenReturn(List.of(cachedBinding));

        Optional<String> token = service.getTokenForTenant("tenant-a");

        assertTrue(token.isPresent());
        assertEquals("cached-token", token.get());
        verify(juziWecomAccountBindingRepository, times(0)).findActiveByTenantId(any());
    }

    @Test
    void resolveBindingShouldInvalidateExpiredBindingCache() {
        JuziWecomAccountBindingService.BindingTarget cached = new JuziWecomAccountBindingService.BindingTarget(
            "binding-1",
            "tenant-a",
            "bot-1",
            "wxid-1",
            "wecom-1",
            "bot-name-1",
            "token-a",
            LocalDateTime.now().minusMinutes(1),
            JuziWecomAccountBinding.AccountStatus.ACTIVE
        );
        when(juziWecomAccountBindingCache.getBinding("tenant-a", "bot-1")).thenReturn(Optional.of(cached));

        Optional<JuziWecomAccountBindingService.BindingTarget> target = service.resolveBinding("tenant-a", "bot-1");

        assertTrue(target.isEmpty());
        verify(juziWecomAccountBindingCache).invalidateBinding("tenant-a", "bot-1");
    }

    @Test
    void getTokenForTenantShouldInvalidateExpiredSendTokenCache() {
        JuziWecomAccountBinding expired = new JuziWecomAccountBinding();
        expired.setTenantId("tenant-a");
        expired.setTokenValue("cached-token");
        expired.setWecomUserId("wecom-1");
        expired.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        expired.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(juziWecomAccountBindingCache.getSendToken("tenant-a")).thenReturn(Optional.of("cached-token"));
        when(juziWecomAccountBindingRepository.findByTenantIdOrderByUpdatedTimeDesc("tenant-a")).thenReturn(List.of(expired));

        Optional<String> token = service.getTokenForTenant("tenant-a");

        assertTrue(token.isEmpty());
        verify(juziWecomAccountBindingCache).invalidateSendToken("tenant-a");
    }

    @Test
    void createOrUpdateBindingShouldInvalidateRelatedCache() {
        JuziWecomAccountBinding existing = new JuziWecomAccountBinding();
        existing.setId("binding-1");
        existing.setTokenValue("old-token");
        existing.setImBotId("bot-1");
        when(juziWecomAccountBindingRepository.findByTenantIdAndImBotId("tenant-a", "bot-2")).thenReturn(Optional.of(existing));
        when(juziWecomAccountBindingRepository.update(any(JuziWecomAccountBinding.class))).thenAnswer(i -> i.getArgument(0));

        service.createOrUpdateBinding("tenant-a", "new-token", "bot-2", "wxid-2", "wecom-2", "bot-name-2", "remark", null);

        verify(juziWecomAccountBindingCache).invalidateBinding("tenant-a", "bot-1");
        verify(juziWecomAccountBindingCache, times(2)).invalidateSendToken("tenant-a");
        verify(juziWecomAccountBindingCache).invalidateBinding("tenant-a", "bot-2");
    }

    @Test
    void listDashboardAccountsShouldMergeManagedBotStatus() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setId("binding-1");
        binding.setTenantId("tenant-a");
        binding.setTokenValue("token-a");
        binding.setImBotId("bot-1");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        when(juziWecomAccountBindingRepository.findByTenantIdOrderByUpdatedTimeDesc("tenant-a"))
            .thenReturn(List.of(binding));
        when(juziManagedBotDirectoryService.listBotsByToken("token-a"))
            .thenReturn(Map.of(
                "bot-1",
                new JuziManagedBotDirectoryService.ManagedBot("bot-1", "wxid-1", "wecom-1", "韩懿留", null, true)
            ));

        List<JuziWecomAccountBindingService.DashboardAccount> results = service.listDashboardAccounts("tenant-a");

        assertEquals(1, results.size());
        assertEquals("binding-1", results.get(0).binding().getId());
        assertEquals("bot-1", results.get(0).managedBot().id());
        assertTrue(results.get(0).managedBot().online());
    }

    @Test
    void updateStatusToActiveConvertsToExpiredWhenExpiredAt() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setId("token-id");
        binding.setTenantId("tenant-a");
        binding.setTokenValue("token-a");
        binding.setImBotId("bot-1");
        binding.setWecomUserId("wecom-1");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.DISABLED);
        binding.setExpiresAt(LocalDateTime.now().minusDays(1));
        when(juziWecomAccountBindingRepository.findById("token-id")).thenReturn(Optional.of(binding));
        when(juziWecomAccountBindingRepository.update(any(JuziWecomAccountBinding.class))).thenAnswer(i -> i.getArgument(0));

        JuziWecomAccountBinding updated = service.updateStatus("tenant-a", "token-id", JuziWecomAccountBinding.AccountStatus.ACTIVE);

        assertEquals(JuziWecomAccountBinding.AccountStatus.EXPIRED, updated.getStatus());
        verify(juziWecomAccountBindingCache).invalidateBinding("tenant-a", updated.getImBotId());
        verify(juziWecomAccountBindingCache).invalidateSendToken("tenant-a");
    }
}
