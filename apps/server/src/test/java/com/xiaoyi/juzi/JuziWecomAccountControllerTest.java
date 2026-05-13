package com.xiaoyi.juzi;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.controller.JuziWecomAccountController;
import com.xiaoyi.juzi.dto.JuziWecomAccountCreateRequest;
import com.xiaoyi.juzi.dto.JuziWecomAccountExpireUpdateRequest;
import com.xiaoyi.juzi.dto.JuziWecomAccountListResponse;
import com.xiaoyi.juzi.dto.JuziWecomAccountStatusUpdateRequest;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.exception.JuziWecomAccountBindingNotFoundException;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class JuziWecomAccountControllerTest {
    @Mock
    private JuziWecomAccountBindingService juziWecomAccountBindingService;
    @Mock
    private TenantContextAccessor tenantContextAccessor;

    private JuziWecomAccountController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-a");
        controller = new JuziWecomAccountController(juziWecomAccountBindingService, tenantContextAccessor);
    }

    @Test
    void listShouldReturnMaskedTokens() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setId("token-1");
        binding.setTenantId("tenant-a");
        binding.setTokenValue("abcdef123456");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        when(juziWecomAccountBindingService.listByTenant("tenant-a")).thenReturn(List.of(binding));

        JuziWecomAccountListResponse response = controller.list().body().getData();

        assertEquals(1, response.total());
        assertTrue(response.accounts().get(0).tokenMasked().contains("***"));
    }

    @Test
    void createShouldDelegateToService() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setId("token-1");
        binding.setTenantId("tenant-a");
        binding.setTokenValue("token-a");
        binding.setImBotId("bot-1");
        binding.setBotWxId("wxid-1");
        binding.setWecomUserId("wecom-1");
        binding.setBotNickName("bot-name-1");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        when(juziWecomAccountBindingService.createOrUpdateBinding(
            eq("tenant-a"),
            eq("token-a"),
            eq("bot-1"),
            eq("wxid-1"),
            eq("wecom-1"),
            eq("bot-name-1"),
            eq("test"),
            any()
        ))
            .thenReturn(binding);

        var response = controller.create(new JuziWecomAccountCreateRequest(
            "token-a",
            "bot-1",
            "wxid-1",
            "wecom-1",
            "bot-name-1",
            "test",
            LocalDateTime.now().plusDays(1)
        ));

        assertEquals(0, response.body().getCode());
        assertEquals("token-1", response.body().getData().id());
        assertEquals("wecom-1", response.body().getData().wecomUserId());
    }

    @Test
    void updateStatusShouldReturnOkWhenTokenMissing() {
        when(juziWecomAccountBindingService.updateStatus("tenant-a", "missing", JuziWecomAccountBinding.AccountStatus.DISABLED))
            .thenThrow(new JuziWecomAccountBindingNotFoundException("句子企微账号绑定不存在"));

        var response = controller.updateStatus("missing", new JuziWecomAccountStatusUpdateRequest(JuziWecomAccountBinding.AccountStatus.DISABLED));

        assertEquals(200, response.code());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void updateExpiresAtShouldReturnUpdatedToken() {
        JuziWecomAccountBinding binding = new JuziWecomAccountBinding();
        binding.setId("token-1");
        binding.setTenantId("tenant-a");
        binding.setTokenValue("token-a");
        binding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);
        binding.setExpiresAt(expiresAt);
        when(juziWecomAccountBindingService.updateExpiresAt("tenant-a", "token-1", expiresAt)).thenReturn(binding);

        var response = controller.updateExpiresAt("token-1", new JuziWecomAccountExpireUpdateRequest(expiresAt));

        assertEquals(0, response.body().getCode());
        assertEquals(expiresAt, response.body().getData().expiresAt());
    }

    @Test
    void updateExpiresAtShouldReturnOkWhenTokenMissing() {
        when(juziWecomAccountBindingService.updateExpiresAt("tenant-a", "missing", null))
            .thenThrow(new JuziWecomAccountBindingNotFoundException("句子企微账号绑定不存在"));

        var response = controller.updateExpiresAt("missing", new JuziWecomAccountExpireUpdateRequest(null));

        assertEquals(200, response.code());
        assertEquals(404, response.body().getCode());
    }
}
