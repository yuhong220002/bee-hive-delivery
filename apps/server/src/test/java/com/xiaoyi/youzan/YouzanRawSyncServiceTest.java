package com.xiaoyi.youzan;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.integration.staging.dto.RawSyncResponse;
import com.xiaoyi.integration.staging.dto.YouzanExternalUseridSyncResponse;
import com.xiaoyi.integration.staging.entity.RawYouzanCustomer;
import com.xiaoyi.integration.staging.entity.RawYouzanOrder;
import com.xiaoyi.integration.staging.repository.RawYouzanCustomerRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanOrderRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanTagRepository;
import com.xiaoyi.youzan.entity.YouzanCredential;
import com.xiaoyi.youzan.repository.YouzanCredentialRepository;
import com.xiaoyi.youzan.service.YouzanManualSyncGateway;
import com.xiaoyi.youzan.service.YouzanRawSyncService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class YouzanRawSyncServiceTest {
    @Mock YouzanCredentialRepository credentialRepository;
    @Mock RawYouzanCustomerRepository customerRepository;
    @Mock RawYouzanTagRepository tagRepository;
    @Mock RawYouzanOrderRepository orderRepository;
    @Mock YouzanManualSyncGateway gateway;
    @Mock TenantContextAccessor tenantContextAccessor;
    @InjectMocks YouzanRawSyncService service;

    @Test
    void syncCustomersAndExternalUserid() {
        YouzanCredential credential = new YouzanCredential();
        credential.setId("cfg-yz");
        credential.setTenantId("tenant-1");
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(credentialRepository.findByIdAndTenantId("cfg-yz", "tenant-1")).thenReturn(Optional.of(credential));
        when(gateway.fetchCustomers(credential)).thenReturn(List.of(new YouzanManualSyncGateway.CustomerPayload("yz-1", "13800138000", LocalDateTime.now(), "{}")));
        when(customerRepository.findByTenantIdAndSourceConfigIdAndYzOpenId("tenant-1", "cfg-yz", "yz-1")).thenReturn(Optional.empty());
        RawSyncResponse rawSyncResponse = service.syncCustomers("cfg-yz");
        assertEquals(1, rawSyncResponse.writtenCount());

        RawYouzanCustomer raw = new RawYouzanCustomer();
        raw.setId("raw-1");
        raw.setYzOpenId("yz-1");
        raw.setSourceConfigId("cfg-yz");
        when(customerRepository.findByTenantIdAndIdIn("tenant-1", List.of("raw-1"))).thenReturn(List.of(raw));
        when(gateway.fetchExternalUserid(credential, "yz-1")).thenReturn("ext-1");
        YouzanExternalUseridSyncResponse response = service.syncExternalUserid("cfg-yz", List.of("raw-1"));
        assertEquals(1, response.successCount());
    }

    @Test
    void syncCustomersByCreatedPageShouldUpsertCustomerDetailPayload() {
        YouzanCredential credential = new YouzanCredential();
        credential.setId("cfg-yz");
        credential.setTenantId("tenant-1");
        LocalDateTime start = LocalDateTime.of(2020, 1, 1, 0, 0, 0);
        LocalDateTime end = LocalDateTime.of(2020, 1, 31, 23, 59, 59);
        LocalDateTime updatedAt = LocalDateTime.of(2020, 1, 15, 12, 0, 0);

        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(credentialRepository.findByIdAndTenantId("cfg-yz", "tenant-1")).thenReturn(Optional.of(credential));
        when(gateway.fetchCustomersByCreated(credential, start, end, 2, 100)).thenReturn(
            new YouzanManualSyncGateway.CustomerPageResult(
                101,
                2,
                List.of(new YouzanManualSyncGateway.CustomerPayload("yz-1", "13800138000", updatedAt, "{\"summary\":true}"))
            )
        );
        when(gateway.fetchCustomersByYzOpenIds(org.mockito.ArgumentMatchers.eq(credential), org.mockito.ArgumentMatchers.<java.util.Set<String>>argThat(ids -> ids.contains("yz-1") && ids.size() == 1))).thenReturn(
            List.of(new YouzanManualSyncGateway.CustomerPayload("yz-1", "13800138000", updatedAt, "{\"detail\":true}"))
        );
        when(customerRepository.findByTenantIdAndSourceConfigIdAndYzOpenId("tenant-1", "cfg-yz", "yz-1")).thenReturn(Optional.empty());

        RawSyncResponse response = service.syncCustomersByCreatedPage("cfg-yz", start, end, 2, 100);

        assertEquals(1, response.writtenCount());
        assertEquals(0, response.failedCount());
        verify(gateway).fetchCustomersByYzOpenIds(org.mockito.ArgumentMatchers.eq(credential), org.mockito.ArgumentMatchers.<java.util.Set<String>>argThat(ids -> ids.contains("yz-1") && ids.size() == 1));
        verify(customerRepository).save(org.mockito.ArgumentMatchers.any(RawYouzanCustomer.class));
    }

    @Test
    void syncCustomersByCreatedPageShouldFailWhenCustomerHasNoMobile() {
        YouzanCredential credential = new YouzanCredential();
        credential.setId("cfg-yz");
        credential.setTenantId("tenant-1");
        LocalDateTime start = LocalDateTime.of(2020, 1, 1, 0, 0, 0);
        LocalDateTime end = LocalDateTime.of(2020, 1, 31, 23, 59, 59);

        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(credentialRepository.findByIdAndTenantId("cfg-yz", "tenant-1")).thenReturn(Optional.of(credential));
        when(gateway.fetchCustomersByCreated(credential, start, end, 1, 100)).thenReturn(
            new YouzanManualSyncGateway.CustomerPageResult(
                2,
                1,
                List.of(
                    new YouzanManualSyncGateway.CustomerPayload("yz-1", "", LocalDateTime.now(), "{}"),
                    new YouzanManualSyncGateway.CustomerPayload("yz-2", "13900139000", LocalDateTime.now(), "{}")
                )
            )
        );
        when(gateway.fetchCustomersByYzOpenIds(org.mockito.ArgumentMatchers.eq(credential), org.mockito.ArgumentMatchers.<java.util.Set<String>>argThat(ids -> ids.contains("yz-1") && ids.contains("yz-2") && ids.size() == 2))).thenReturn(
            List.of(new YouzanManualSyncGateway.CustomerPayload("yz-2", "13900139000", LocalDateTime.now(), "{\"detail\":true}"))
        );
        when(customerRepository.findByTenantIdAndSourceConfigIdAndYzOpenId("tenant-1", "cfg-yz", "yz-2")).thenReturn(Optional.empty());

        RawSyncResponse response = service.syncCustomersByCreatedPage("cfg-yz", start, end, 1, 100);

        assertEquals(1, response.writtenCount());
        assertEquals(1, response.failedCount());
    }

    @Test
    void syncOrdersByCreatedPageShouldUpsertRawYouzanOrder() {
        YouzanCredential credential = new YouzanCredential();
        credential.setId("cfg-yz");
        credential.setTenantId("tenant-1");
        LocalDateTime start = LocalDateTime.of(2020, 1, 1, 0, 0, 0);
        LocalDateTime end = LocalDateTime.of(2020, 1, 31, 23, 59, 59);
        LocalDateTime updatedAt = LocalDateTime.of(2020, 1, 15, 12, 0, 0);

        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(credentialRepository.findByIdAndTenantId("cfg-yz", "tenant-1")).thenReturn(Optional.of(credential));
        when(gateway.fetchOrdersByCreated(credential, start, end, 2, 100)).thenReturn(
            new YouzanManualSyncGateway.OrderPageResult(
                101,
                2,
                List.of(new YouzanManualSyncGateway.OrderPayload("tid-1", "yz-list-1", updatedAt, "{\"summary\":true}"))
            )
        );
        when(gateway.fetchOrderDetail(credential, "tid-1")).thenReturn(
            new YouzanManualSyncGateway.OrderPayload("tid-1", "yz-detail-1", updatedAt, "{\"detail\":true}")
        );
        when(orderRepository.findByTenantIdAndSourceConfigIdAndTid("tenant-1", "cfg-yz", "tid-1")).thenReturn(Optional.empty());

        RawSyncResponse response = service.syncOrdersByCreatedPage("cfg-yz", start, end, 2, 100);

        assertEquals(1, response.writtenCount());
        assertEquals(0, response.failedCount());
        verify(gateway).fetchOrderDetail(credential, "tid-1");
        verify(orderRepository).save(org.mockito.ArgumentMatchers.any(RawYouzanOrder.class));
    }

    @Test
    void syncOrdersByCreatedPageShouldCountDetailFailures() {
        YouzanCredential credential = new YouzanCredential();
        credential.setId("cfg-yz");
        credential.setTenantId("tenant-1");
        LocalDateTime start = LocalDateTime.of(2020, 1, 1, 0, 0, 0);
        LocalDateTime end = LocalDateTime.of(2020, 1, 31, 23, 59, 59);

        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");
        when(credentialRepository.findByIdAndTenantId("cfg-yz", "tenant-1")).thenReturn(Optional.of(credential));
        when(gateway.fetchOrdersByCreated(credential, start, end, 1, 100)).thenReturn(
            new YouzanManualSyncGateway.OrderPageResult(
                2,
                1,
                List.of(
                    new YouzanManualSyncGateway.OrderPayload("tid-1", "yz-1", LocalDateTime.now(), "{}"),
                    new YouzanManualSyncGateway.OrderPayload("tid-2", "yz-2", LocalDateTime.now(), "{}")
                )
            )
        );
        when(gateway.fetchOrderDetail(credential, "tid-1")).thenThrow(new IllegalStateException("detail failed"));
        when(gateway.fetchOrderDetail(credential, "tid-2")).thenReturn(
            new YouzanManualSyncGateway.OrderPayload("tid-2", "yz-detail-2", LocalDateTime.now(), "{\"detail\":true}")
        );
        when(orderRepository.findByTenantIdAndSourceConfigIdAndTid("tenant-1", "cfg-yz", "tid-2")).thenReturn(Optional.empty());

        RawSyncResponse response = service.syncOrdersByCreatedPage("cfg-yz", start, end, 1, 100);

        assertEquals(1, response.writtenCount());
        assertEquals(1, response.failedCount());
        verify(gateway).fetchOrderDetail(credential, "tid-1");
        verify(gateway).fetchOrderDetail(credential, "tid-2");
    }
}
