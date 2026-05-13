package com.xiaoyi.wework;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.wework.config.WeworkProperties;
import com.xiaoyi.wework.entity.WeworkConfig;
import com.xiaoyi.wework.repository.WeworkConfigRepository;
import com.xiaoyi.wework.service.TenantAwareWxCpServiceFactory;
import com.xiaoyi.wework.service.WeworkContactDiscoveryService;
import me.chanjar.weixin.common.error.WxError;
import me.chanjar.weixin.common.error.WxErrorException;
import me.chanjar.weixin.cp.api.WxCpService;
import me.chanjar.weixin.cp.api.WxCpUserService;
import me.chanjar.weixin.cp.bean.WxCpUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeworkContactDiscoveryServiceTest {

    @Mock
    WeworkConfigRepository weworkConfigRepository;
    @Mock
    TenantContextAccessor tenantContextAccessor;
    @Mock
    TenantAwareWxCpServiceFactory wxCpServiceFactory;
    @Mock
    WeworkProperties weworkProperties;
    @Mock
    WxCpService wxCpService;
    @Mock
    WxCpUserService userService;

    @Test
    void discoverShouldDeduplicateExternalUserIds() throws Exception {
        WeworkContactDiscoveryService service = new WeworkContactDiscoveryService(
            weworkConfigRepository,
            tenantContextAccessor,
            wxCpServiceFactory,
            weworkProperties,
            new ObjectMapper()
        );

        WeworkConfig config = new WeworkConfig();
        config.setId("cfg-1");
        config.setTenantId("tenant-1");

        WxCpUser user1 = new WxCpUser();
        user1.setUserId("owner-1");
        user1.setStatus(1);
        WxCpUser user2 = new WxCpUser();
        user2.setUserId("owner-2");
        user2.setStatus(1);

        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(weworkConfigRepository.findByIdAndTenantId("cfg-1", "tenant-1")).thenReturn(Optional.of(config));
        when(wxCpServiceFactory.getWxCpService("tenant-1")).thenReturn(wxCpService);
        when(wxCpService.getUserService()).thenReturn(userService);
        when(userService.listByDepartment(anyLong(), eq(true), eq(0))).thenReturn(List.of(user1, user2));
        when(wxCpService.get(anyString(), any()))
            .thenReturn("{\"errcode\":0,\"errmsg\":\"ok\",\"external_userid\":[\"ext-1\",\"ext-2\"]}")
            .thenReturn("{\"errcode\":0,\"errmsg\":\"ok\",\"external_userid\":[\"ext-2\",\"ext-3\"]}");

        WeworkContactDiscoveryService.DiscoveryResult result = service.discover("cfg-1", true, 1000);

        assertEquals(2, result.ownerCount());
        assertEquals(3, result.contacts().size());
        assertEquals("owner-1", result.contacts().get(1).ownerUserId());
        assertEquals("ext-2", result.contacts().get(1).externalUserId());
    }

    @Test
    void discoverShouldSkipOwnersWithoutExternalContacts() throws Exception {
        WeworkContactDiscoveryService service = new WeworkContactDiscoveryService(
            weworkConfigRepository,
            tenantContextAccessor,
            wxCpServiceFactory,
            weworkProperties,
            new ObjectMapper()
        );

        WeworkConfig config = new WeworkConfig();
        config.setId("cfg-1");
        config.setTenantId("tenant-1");

        WxCpUser user1 = new WxCpUser();
        user1.setUserId("owner-1");
        user1.setStatus(1);
        WxCpUser user2 = new WxCpUser();
        user2.setUserId("owner-2");
        user2.setStatus(1);

        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(weworkConfigRepository.findByIdAndTenantId("cfg-1", "tenant-1")).thenReturn(Optional.of(config));
        when(wxCpServiceFactory.getWxCpService("tenant-1")).thenReturn(wxCpService);
        when(wxCpService.getUserService()).thenReturn(userService);
        when(userService.listByDepartment(anyLong(), eq(true), eq(0))).thenReturn(List.of(user1, user2));
        when(wxCpService.get(anyString(), any()))
            .thenThrow(new WxErrorException(new WxError(84061, "not external contact")))
            .thenReturn("{\"errcode\":0,\"errmsg\":\"ok\",\"external_userid\":[\"ext-3\"]}");

        WeworkContactDiscoveryService.DiscoveryResult result = service.discover("cfg-1", true, 1000);

        assertEquals(2, result.ownerCount());
        assertEquals(1, result.contacts().size());
        assertEquals("owner-2", result.contacts().getFirst().ownerUserId());
        assertEquals("ext-3", result.contacts().getFirst().externalUserId());
    }
}
