package com.xiaoyi.integration.fusion;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customerorder.service.CustomerOrderService;
import com.xiaoyi.customertag.repository.CustomerTagBindingRepository;
import com.xiaoyi.integration.fusion.dto.CustomerFusionResponse;
import com.xiaoyi.integration.fusion.dto.OrderFusionResponse;
import com.xiaoyi.integration.fusion.dto.TagBindingReplayResponse;
import com.xiaoyi.integration.fusion.exception.FusionOperationException;
import com.xiaoyi.integration.fusion.service.CustomerFusionService;
import com.xiaoyi.integration.fusion.service.FusionErrorLogService;
import com.xiaoyi.integration.fusion.service.OrderFusionService;
import com.xiaoyi.integration.fusion.service.TagBindingReplayService;
import com.xiaoyi.integration.fusion.service.TagDefinitionFusionService;
import com.xiaoyi.integration.staging.entity.RawWeworkContact;
import com.xiaoyi.integration.staging.entity.RawWeworkTag;
import com.xiaoyi.integration.staging.entity.RawYouzanCustomer;
import com.xiaoyi.integration.staging.entity.RawYouzanOrder;
import com.xiaoyi.integration.staging.enums.ExternalUseridStatus;
import com.xiaoyi.integration.staging.enums.RawSyncStatus;
import com.xiaoyi.integration.staging.repository.RawWeworkContactRepository;
import com.xiaoyi.integration.staging.repository.RawWeworkTagRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanCustomerRepository;
import com.xiaoyi.integration.staging.repository.RawYouzanOrderRepository;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest
class FusionFlowIntegrationTest {
    @Inject TenantContextAccessor tenantContextAccessor;
    @Inject RawWeworkContactRepository rawWeworkContactRepository;
    @Inject RawWeworkTagRepository rawWeworkTagRepository;
    @Inject RawYouzanCustomerRepository rawYouzanCustomerRepository;
    @Inject RawYouzanOrderRepository rawYouzanOrderRepository;
    @Inject TagDefinitionFusionService tagDefinitionFusionService;
    @Inject CustomerFusionService customerFusionService;
    @Inject TagBindingReplayService tagBindingReplayService;
    @Inject OrderFusionService orderFusionService;
    @Inject FusionErrorLogService fusionErrorLogService;
    @Inject CustomerTagBindingRepository customerTagBindingRepository;
    @Inject CustomerOrderService customerOrderService;

    @Test
    void manualFusionChainWorksAndIsIdempotent() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        RawWeworkTag group = tenantContextAccessor.withTenantId(tenantId, () -> saveWeworkTag("cfg-ww", "GROUP", "g-1", null, "{\"group_name\":\"来源\"}"));
        RawWeworkTag tag = tenantContextAccessor.withTenantId(tenantId, () -> saveWeworkTag("cfg-ww", "TAG", "tag-1", "g-1", "{\"name\":\"高价值\"}"));
        RawWeworkContact contact = tenantContextAccessor.withTenantId(tenantId, () -> saveWeworkContact("cfg-ww", "ext-1", "{" +
            "\"external_contact\":{\"external_userid\":\"ext-1\",\"name\":\"Alice\",\"mobile\":\"13800138000\",\"tag_id\":[\"tag-1\"]}," +
            "\"follow_user\":[{\"remark\":\"vip\"}]" +
            "}"));
        RawYouzanCustomer yzCustomer = tenantContextAccessor.withTenantId(tenantId, () -> saveYouzanCustomer("cfg-yz", "yz-1", "ext-1", ExternalUseridStatus.SUCCESS, "{" +
            "\"user\":{\"nick_name\":\"Alice YZ\",\"email\":\"alice@example.com\",\"labels\":[\"tag-1\"]}}"));
        RawYouzanOrder order = tenantContextAccessor.withTenantId(tenantId, () -> saveYouzanOrder("cfg-yz", "tid-1", "yz-1", "{\"tid\":\"tid-1\",\"buyer_open_id\":\"yz-1\",\"status\":\"PAID\",\"payment\":\"99.99\"}"));

        tenantContextAccessor.withTenantId(tenantId, () -> tagDefinitionFusionService.fuse("wework", List.of(group.getId(), tag.getId())));
        CustomerFusionResponse weworkFusion = tenantContextAccessor.withTenantId(tenantId, () -> customerFusionService.fuse(tenantId, "wework", contact.getId()));
        TagBindingReplayResponse replay1 = tenantContextAccessor.withTenantId(tenantId, () -> tagBindingReplayService.replay("wework", contact.getId()));
        TagBindingReplayResponse replay2 = tenantContextAccessor.withTenantId(tenantId, () -> tagBindingReplayService.replay("wework", contact.getId()));
        CustomerFusionResponse youzanFusion = tenantContextAccessor.withTenantId(tenantId, () -> customerFusionService.fuse(tenantId, "youzan", yzCustomer.getId()));
        OrderFusionResponse orderFusion1 = tenantContextAccessor.withTenantId(tenantId, () -> orderFusionService.fuse(order.getId()));
        OrderFusionResponse orderFusion2 = tenantContextAccessor.withTenantId(tenantId, () -> orderFusionService.fuse(order.getId()));

        assertEquals(weworkFusion.assetId(), youzanFusion.assetId());
        assertEquals(1, tenantContextAccessor.withTenantId(tenantId, () -> customerTagBindingRepository.findByTenantIdAndAssetId(tenantId, weworkFusion.assetId()).size()));
        assertEquals(1, tenantContextAccessor.withTenantId(tenantId, () -> customerOrderService.listByAssetId(weworkFusion.assetId()).size()));
        assertEquals(orderFusion1.orderId(), orderFusion2.orderId());
        assertTrue(replay1.bindingCount() >= 1);
        assertTrue(replay2.bindingCount() >= 1);
    }

    @Test
    void pendingCustomerAndMissingOrderAssetWriteErrors() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        RawYouzanCustomer pending = tenantContextAccessor.withTenantId(tenantId, () -> saveYouzanCustomer("cfg-yz", "yz-pending", null, ExternalUseridStatus.PENDING, "{\"user\":{\"nick_name\":\"Bob\"}}"));
        RawYouzanOrder order = tenantContextAccessor.withTenantId(tenantId, () -> saveYouzanOrder("cfg-yz", "tid-missing", "yz-missing", "{\"tid\":\"tid-missing\",\"buyer_open_id\":\"yz-missing\"}"));

        assertThrows(FusionOperationException.class, () -> tenantContextAccessor.withTenantId(tenantId, () -> customerFusionService.fuse(tenantId, "youzan", pending.getId())));
        assertThrows(FusionOperationException.class, () -> tenantContextAccessor.withTenantId(tenantId, () -> orderFusionService.fuse(order.getId())));
        assertEquals(2L, tenantContextAccessor.withTenantId(tenantId, () -> fusionErrorLogService.search(0, 20, null, null, false).getTotalSize()));
        assertEquals(0, tenantContextAccessor.withTenantId("other-" + UlidCreator.getUlid(), () -> fusionErrorLogService.search(0, 20, null, null, false).getContent().size()));
    }

    private RawWeworkTag saveWeworkTag(String configId, String type, String sourceTagId, String groupId, String payloadJson) {
        RawWeworkTag tag = new RawWeworkTag();
        tag.setSourceConfigId(configId);
        tag.setTagType(type);
        tag.setSourceTagId(sourceTagId);
        tag.setGroupId(groupId);
        tag.setPayloadJson(payloadJson);
        tag.setSyncStatus(RawSyncStatus.SUCCESS);
        return rawWeworkTagRepository.save(tag);
    }

    private RawWeworkContact saveWeworkContact(String configId, String externalUserid, String payloadJson) {
        RawWeworkContact contact = new RawWeworkContact();
        contact.setSourceConfigId(configId);
        contact.setExternalUserid(externalUserid);
        contact.setPayloadJson(payloadJson);
        contact.setSyncStatus(RawSyncStatus.SUCCESS);
        return rawWeworkContactRepository.save(contact);
    }

    private RawYouzanCustomer saveYouzanCustomer(String configId, String yzOpenId, String externalUserid, ExternalUseridStatus status, String payloadJson) {
        RawYouzanCustomer customer = new RawYouzanCustomer();
        customer.setSourceConfigId(configId);
        customer.setYzOpenId(yzOpenId);
        customer.setExternalUserid(externalUserid);
        customer.setExternalUseridStatus(status);
        customer.setPayloadJson(payloadJson);
        customer.setSyncStatus(RawSyncStatus.SUCCESS);
        return rawYouzanCustomerRepository.save(customer);
    }

    private RawYouzanOrder saveYouzanOrder(String configId, String tid, String yzOpenId, String payloadJson) {
        RawYouzanOrder order = new RawYouzanOrder();
        order.setSourceConfigId(configId);
        order.setTid(tid);
        order.setYzOpenId(yzOpenId);
        order.setPayloadJson(payloadJson);
        order.setSyncStatus(RawSyncStatus.SUCCESS);
        return rawYouzanOrderRepository.save(order);
    }
}
