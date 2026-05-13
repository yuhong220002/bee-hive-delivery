package com.xiaoyi.juzi;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.controller.WecomAccountController;
import com.xiaoyi.juzi.dto.WecomAccountListItemResponse;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.service.JuziManagedBotDirectoryService;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

class WecomAccountControllerTest {
    @Mock
    private JuziWecomAccountBindingService juziWecomAccountBindingService;
    @Mock
    private TenantContextAccessor tenantContextAccessor;

    private WecomAccountController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-a");
        controller = new WecomAccountController(juziWecomAccountBindingService, tenantContextAccessor);
    }

    @Test
    void listAccountsShouldMapBindingsToWecomListItems() {
        LocalDateTime createdTime = LocalDateTime.of(2026, 4, 9, 10, 0);
        LocalDateTime updatedTime = LocalDateTime.of(2026, 4, 9, 12, 0);

        JuziWecomAccountBinding activeBinding = new JuziWecomAccountBinding();
        activeBinding.setId("binding-1");
        activeBinding.setTenantId("tenant-a");
        activeBinding.setRemark("小翊AI");
        activeBinding.setImBotId("im-bot-1");
        activeBinding.setBotWxId("hosted-bot-1");
        activeBinding.setWecomUserId("wecom-user-1");
        activeBinding.setStatus(JuziWecomAccountBinding.AccountStatus.ACTIVE);
        activeBinding.setCreatedTime(createdTime);
        activeBinding.setUpdatedTime(updatedTime);

        JuziWecomAccountBinding disabledBinding = new JuziWecomAccountBinding();
        disabledBinding.setId("binding-2");
        disabledBinding.setTenantId("tenant-a");
        disabledBinding.setImBotId("im-bot-2");
        disabledBinding.setStatus(JuziWecomAccountBinding.AccountStatus.DISABLED);
        disabledBinding.setCreatedTime(createdTime.minusDays(1));
        disabledBinding.setUpdatedTime(updatedTime.minusHours(1));

        JuziManagedBotDirectoryService.ManagedBot onlineManagedBot = new JuziManagedBotDirectoryService.ManagedBot(
            "im-bot-1",
            "hosted-bot-1",
            "wecom-user-1",
            "小翊AI",
            "https://example.com/avatar.png",
            true
        );
        JuziManagedBotDirectoryService.ManagedBot offlineManagedBot = new JuziManagedBotDirectoryService.ManagedBot(
            "im-bot-2",
            "hosted-bot-2",
            "wecom-user-2",
            "bot-2",
            null,
            true
        );

        when(juziWecomAccountBindingService.listDashboardAccounts("tenant-a"))
            .thenReturn(List.of(
                new JuziWecomAccountBindingService.DashboardAccount(activeBinding, onlineManagedBot),
                new JuziWecomAccountBindingService.DashboardAccount(disabledBinding, offlineManagedBot)
            ));

        var response = controller.listAccounts();
        List<WecomAccountListItemResponse> items = response.body().getData();

        assertEquals(200, response.code());
        assertEquals(0, response.body().getCode());
        assertEquals(2, items.size());
        assertEquals("binding-1", items.get(0).id());
        assertEquals("小翊AI", items.get(0).name());
        assertEquals("im-bot-1", items.get(0).alias());
        assertEquals("online", items.get(0).onlineStatus());
        assertEquals("im-bot-1", items.get(0).accountId());
        assertEquals("hosted-bot-1", items.get(0).managedAccount().name());
        assertEquals("wecom-user-1", items.get(0).managedAccount().userId());
        assertEquals(createdTime, items.get(0).boundAt());
        assertEquals(updatedTime, items.get(0).lastActiveAt());
        assertEquals("https://example.com/avatar.png", items.get(0).avatar());
        assertEquals("bot-2", items.get(1).name());
        assertEquals("offline", items.get(1).onlineStatus());
    }
}
