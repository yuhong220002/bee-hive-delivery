package com.xiaoyi.customerasset;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customerasset.dto.CreateCustomerAssetRequest;
import com.xiaoyi.customerasset.dto.UpdateCustomerAssetRequest;
import com.xiaoyi.customerasset.entity.CustomerAsset;
import com.xiaoyi.customerasset.enums.CustomerAssetStatus;
import com.xiaoyi.customerasset.exception.CustomerAssetNotFoundException;
import com.xiaoyi.customerasset.exception.DuplicateContactException;
import com.xiaoyi.customerasset.exception.InvalidStatusTransitionException;
import com.xiaoyi.customerasset.service.CustomerAssetService;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest
class CustomerAssetServiceTest {
    @Inject TenantContextAccessor tenantContextAccessor;
    @Inject CustomerAssetService customerAssetService;

    @Test
    void createAndGetById() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        CustomerAsset created = tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("Alice");
            req.setMobile("13800000001");
            req.setAvatar("https://example.com/a.png");
            req.setCompany("ACME");
            req.setRemark("vip");
            return customerAssetService.create(req);
        });

        CustomerAsset found = tenantContextAccessor.withTenantId(tenantId, () -> customerAssetService.getById(created.getId()));
        assertEquals("Alice", found.getDisplayName());
        assertEquals("https://example.com/a.png", found.getAvatar());
        assertEquals(CustomerAssetStatus.ENABLED, found.getStatus());
    }

    @Test
    void rejectsDuplicateContactInSameTenant() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("Bob");
            req.setMobile("13800000002");
            customerAssetService.create(req);
        });

        assertThrows(DuplicateContactException.class, () -> tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("Bob2");
            req.setMobile("13800000002");
            return customerAssetService.create(req);
        }));
    }

    @Test
    void updateChecksDuplicateAgainstOtherAsset() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        CustomerAsset first = tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("First");
            req.setMobile("13800000010");
            return customerAssetService.create(req);
        });
        CustomerAsset second = tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("Second");
            req.setMobile("13800000011");
            return customerAssetService.create(req);
        });

        assertThrows(DuplicateContactException.class, () -> tenantContextAccessor.withTenantId(tenantId, () -> {
            UpdateCustomerAssetRequest req = new UpdateCustomerAssetRequest();
            req.setDisplayName(second.getDisplayName());
            req.setMobile(first.getMobile());
            return customerAssetService.update(second.getId(), req);
        }));
    }

    @Test
    void softDeleteThenDetailReturnsNotFound() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        CustomerAsset created = tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("Carol");
            req.setEmail("carol@example.com");
            return customerAssetService.create(req);
        });
        tenantContextAccessor.withTenantId(tenantId, () -> customerAssetService.updateStatus(created.getId(), CustomerAssetStatus.DELETED));
        assertThrows(CustomerAssetNotFoundException.class, () -> tenantContextAccessor.withTenantId(tenantId, () -> customerAssetService.getById(created.getId())));
    }

    @Test
    void rejectsInvalidStatusTransitionFromDeleted() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        CustomerAsset created = tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("Dave");
            req.setEmail("dave@example.com");
            return customerAssetService.create(req);
        });
        tenantContextAccessor.withTenantId(tenantId, () -> customerAssetService.updateStatus(created.getId(), CustomerAssetStatus.DELETED));
        assertThrows(InvalidStatusTransitionException.class, () -> tenantContextAccessor.withTenantId(tenantId, () -> customerAssetService.updateStatus(created.getId(), CustomerAssetStatus.ENABLED)));
    }
}
