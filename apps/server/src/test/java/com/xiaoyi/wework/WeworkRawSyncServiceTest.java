package com.xiaoyi.wework;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.integration.staging.dto.RawSyncResponse;
import com.xiaoyi.integration.staging.entity.RawWeworkContact;
import com.xiaoyi.integration.staging.repository.RawWeworkContactRepository;
import com.xiaoyi.integration.staging.repository.RawWeworkTagRepository;
import com.xiaoyi.wework.config.WeworkProperties;
import com.xiaoyi.wework.entity.WeworkConfig;
import com.xiaoyi.wework.repository.WeworkConfigRepository;
import com.xiaoyi.wework.service.TenantAwareWxCpServiceFactory;
import com.xiaoyi.wework.service.WeworkRawSyncService;
import me.chanjar.weixin.cp.api.WxCpService;
import me.chanjar.weixin.cp.api.WxCpUserService;
import me.chanjar.weixin.cp.api.WxCpExternalContactService;
import me.chanjar.weixin.cp.bean.WxCpUser;
import me.chanjar.weixin.cp.bean.external.contact.WxCpExternalContactInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class WeworkRawSyncServiceTest {
    @Mock WeworkConfigRepository configRepository;
    @Mock RawWeworkContactRepository contactRepository;
    @Mock RawWeworkTagRepository tagRepository;
    @Mock TenantContextAccessor tenantContextAccessor;
    @Mock TenantAwareWxCpServiceFactory wxCpServiceFactory;
    @Mock WeworkProperties weworkProperties;
    @Mock WxCpService wxCpService;
    @Mock WxCpUserService wxCpUserService;
    @Mock WxCpExternalContactService externalContactService;

    @Test
    void syncContactsWritesRawRecords() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        WeworkRawSyncService service = new WeworkRawSyncService(
            configRepository,
            contactRepository,
            tagRepository,
            null,
            tenantContextAccessor,
            wxCpServiceFactory,
            new ObjectMapper(),
            weworkProperties,
            executor
        );
        WeworkConfig config = new WeworkConfig();
        config.setId("cfg-1");
        config.setTenantId("tenant-1");
        WxCpUser employee = new WxCpUser();
        employee.setUserId("user-1");
        WxCpExternalContactInfo detail = new WxCpExternalContactInfo();

        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(configRepository.findByIdAndTenantId("cfg-1", "tenant-1")).thenReturn(Optional.of(config));
        when(wxCpServiceFactory.getWxCpService("tenant-1")).thenReturn(wxCpService);
        when(wxCpService.getUserService()).thenReturn(wxCpUserService);
        when(wxCpService.getExternalContactService()).thenReturn(externalContactService);
        when(wxCpUserService.listByDepartment(anyLong(), eq(true), eq(0))).thenReturn(List.of(employee));
        when(wxCpService.get(anyString(), any()))
            .thenReturn("{\"errcode\":0,\"errmsg\":\"ok\",\"external_userid\":[\"ext-1\"]}");
        when(externalContactService.getContactDetail("ext-1", null)).thenReturn(detail);
        when(contactRepository.findByTenantIdAndSourceConfigIdAndExternalUserid("tenant-1", "cfg-1", "ext-1")).thenReturn(Optional.empty());

        RawSyncResponse response = service.syncContacts("cfg-1");

        assertEquals(1, response.writtenCount());
        assertEquals(0, response.failedCount());
        executor.shutdownNow();
    }

    @Test
    void syncContactDetailsShouldRemainIdempotentWhenRerunSameExternalUser() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        WeworkRawSyncService service = new WeworkRawSyncService(
            configRepository,
            contactRepository,
            tagRepository,
            null,
            tenantContextAccessor,
            wxCpServiceFactory,
            new ObjectMapper(),
            weworkProperties,
            executor
        );

        WeworkConfig config = new WeworkConfig();
        config.setId("cfg-1");
        config.setTenantId("tenant-1");
        WxCpExternalContactInfo detail = new WxCpExternalContactInfo();
        RawWeworkContact existed = new RawWeworkContact();
        existed.setId("raw-1");
        existed.setTenantId("tenant-1");
        existed.setSourceConfigId("cfg-1");
        existed.setExternalUserid("ext-1");

        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(tenantContextAccessor.withTenantId(eq("tenant-1"), any(Supplier.class)))
            .thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        when(configRepository.findByIdAndTenantId("cfg-1", "tenant-1")).thenReturn(Optional.of(config));
        when(wxCpServiceFactory.getWxCpService("tenant-1")).thenReturn(wxCpService);
        when(wxCpService.getExternalContactService()).thenReturn(externalContactService);
        when(externalContactService.getContactDetail("ext-1", null)).thenReturn(detail);
        when(contactRepository.findByTenantIdAndSourceConfigIdAndExternalUserid("tenant-1", "cfg-1", "ext-1"))
            .thenReturn(Optional.empty())
            .thenReturn(Optional.of(existed));

        WeworkRawSyncService.DetailSyncResult first = service.syncContactDetails("cfg-1", List.of("ext-1"), 1);
        WeworkRawSyncService.DetailSyncResult second = service.syncContactDetails("cfg-1", List.of("ext-1"), 1);

        assertEquals(1, first.successCount());
        assertEquals(1, second.successCount());
        verify(contactRepository, times(1)).save(any(RawWeworkContact.class));
        verify(contactRepository, times(1)).update(any(RawWeworkContact.class));
        executor.shutdownNow();
    }
}
