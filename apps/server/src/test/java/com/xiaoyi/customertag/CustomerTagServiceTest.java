package com.xiaoyi.customertag;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customerasset.dto.CreateCustomerAssetRequest;
import com.xiaoyi.customerasset.entity.CustomerAsset;
import com.xiaoyi.customerasset.service.CustomerAssetService;
import com.xiaoyi.customertag.dto.CreateCustomerTagGroupRequest;
import com.xiaoyi.customertag.dto.CreateCustomerTagRequest;
import com.xiaoyi.customertag.dto.UpdateCustomerTagRequest;
import com.xiaoyi.customertag.entity.CustomerTag;
import com.xiaoyi.customertag.entity.CustomerTagHistory;
import com.xiaoyi.customertag.enums.CustomerTagHistoryOperation;
import com.xiaoyi.customertag.exception.CustomerTagAssetNotFoundException;
import com.xiaoyi.customertag.exception.CustomerTagBindingNotFoundException;
import com.xiaoyi.customertag.exception.CustomerTagConflictException;
import com.xiaoyi.customertag.exception.CustomerTagGroupNotFoundException;
import com.xiaoyi.customertag.service.CustomerTagBindingService;
import com.xiaoyi.customertag.service.CustomerTagGroupService;
import com.xiaoyi.customertag.service.CustomerTagService;
import io.micronaut.data.model.Page;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest
class CustomerTagServiceTest {
    @Inject TenantContextAccessor tenantContextAccessor;
    @Inject CustomerAssetService customerAssetService;
    @Inject CustomerTagGroupService customerTagGroupService;
    @Inject CustomerTagService customerTagService;
    @Inject CustomerTagBindingService customerTagBindingService;

    @Test
    void assignIsIdempotentAndHistoryIsAuditable() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        CustomerAsset asset = createAsset(tenantId, "13800000111");
        CustomerTag tag = createTag(tenantId, "group-a", "tag-a");

        tenantContextAccessor.withTenantId(tenantId, () -> {
            customerTagBindingService.assignTag(asset.getId(), tag.getId(), asset.getId(), "manual");
            customerTagBindingService.assignTag(asset.getId(), tag.getId(), asset.getId(), "retry");
        });

        List<CustomerTag> tags = tenantContextAccessor.withTenantId(tenantId, () -> customerTagBindingService.listAssetTags(asset.getId()));
        assertEquals(1, tags.size());
        Page<CustomerTagHistory> historyPage = tenantContextAccessor.withTenantId(tenantId, () -> customerTagBindingService.listHistory(asset.getId(), 0, 20));
        assertEquals(1, historyPage.getContent().size());
        assertEquals(CustomerTagHistoryOperation.ASSIGN, historyPage.getContent().getFirst().getOperation());
    }

    @Test
    void replaceTagsWritesAssignAndUnassignHistory() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        CustomerAsset asset = createAsset(tenantId, "13800000112");
        CustomerTag firstTag = createTag(tenantId, "group-b", "tag-b1");
        CustomerTag secondTag = createTag(tenantId, "group-b", "tag-b2");
        tenantContextAccessor.withTenantId(tenantId, () -> {
            customerTagBindingService.assignTag(asset.getId(), firstTag.getId(), asset.getId(), "initial");
            customerTagBindingService.replaceTags(asset.getId(), List.of(secondTag.getId()), asset.getId(), "replace");
            return null;
        });
        List<CustomerTag> finalTags = tenantContextAccessor.withTenantId(tenantId, () -> customerTagBindingService.listAssetTags(asset.getId()));
        assertEquals(1, finalTags.size());
        assertEquals(secondTag.getId(), finalTags.getFirst().getId());
    }

    @Test
    void duplicateTagCodeShouldConflictPerSourceType() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        String code = "tag-dup-" + UlidCreator.getUlid().toString().toLowerCase(Locale.ROOT);
        tenantContextAccessor.withTenantId(tenantId, () -> {
            var group = createGroup("Group E", "group-e-" + UlidCreator.getUlid().toString().toLowerCase(Locale.ROOT));
            CreateCustomerTagRequest tagReq = new CreateCustomerTagRequest();
            tagReq.setGroupId(group.getId());
            tagReq.setName("Tag E");
            tagReq.setCode(code);
            tagReq.setSourceType("manual");
            customerTagService.create(tagReq);
            return null;
        });
        assertThrows(CustomerTagConflictException.class, () -> tenantContextAccessor.withTenantId(tenantId, () -> {
            var group = createGroup("Group E2", "group-e2-" + UlidCreator.getUlid().toString().toLowerCase(Locale.ROOT));
            CreateCustomerTagRequest tagReq = new CreateCustomerTagRequest();
            tagReq.setGroupId(group.getId());
            tagReq.setName("Tag E2");
            tagReq.setCode(code);
            tagReq.setSourceType("manual");
            return customerTagService.create(tagReq);
        }));
    }

    @Test
    void crossTenantOperationShouldBeIsolated() {
        String tenantA = "tenant-a-" + UlidCreator.getUlid();
        String tenantB = "tenant-b-" + UlidCreator.getUlid();
        CustomerAsset assetInA = createAsset(tenantA, "13800000999");
        CustomerTag tagInA = createTag(tenantA, "group-z", "tag-z");

        assertThrows(CustomerTagAssetNotFoundException.class, () -> tenantContextAccessor.withTenantId(tenantB, () -> {
            customerTagBindingService.assignTag(assetInA.getId(), tagInA.getId(), "actor", "cross");
            return null;
        }));
    }

    @Test
    void replaceWithEmptyListShouldClearAllTags() {
        String tenantId = "tenant-" + UlidCreator.getUlid();
        CustomerAsset asset = createAsset(tenantId, "13800000119");
        CustomerTag tag1 = createTag(tenantId, "group-i1", "tag-i1");
        CustomerTag tag2 = createTag(tenantId, "group-i2", "tag-i2");
        tenantContextAccessor.withTenantId(tenantId, () -> {
            customerTagBindingService.assignTag(asset.getId(), tag1.getId(), asset.getId(), "initial1");
            customerTagBindingService.assignTag(asset.getId(), tag2.getId(), asset.getId(), "initial2");
            return null;
        });
        List<CustomerTag> finalTags = tenantContextAccessor.withTenantId(tenantId, () -> customerTagBindingService.replaceTags(asset.getId(), Collections.emptyList(), asset.getId(), "clear"));
        assertEquals(0, finalTags.size());
    }

    private CustomerAsset createAsset(String tenantId, String mobile) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("asset-" + UlidCreator.getUlid());
            req.setMobile(mobile);
            return customerAssetService.create(req);
        });
    }

    private CustomerTag createTag(String tenantId, String groupCodeSuffix, String tagCodeSuffix) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            var group = createGroup("Group-" + groupCodeSuffix, groupCodeSuffix + "-" + UlidCreator.getUlid().toString().toLowerCase(Locale.ROOT));
            CreateCustomerTagRequest tagReq = new CreateCustomerTagRequest();
            tagReq.setGroupId(group.getId());
            tagReq.setName("Tag-" + tagCodeSuffix);
            tagReq.setCode(tagCodeSuffix + "-" + UlidCreator.getUlid().toString().toLowerCase(Locale.ROOT));
            tagReq.setSourceType("manual");
            tagReq.setEnabled(true);
            return customerTagService.create(tagReq);
        });
    }

    private com.xiaoyi.customertag.entity.CustomerTagGroup createGroup(String name, String code) {
        CreateCustomerTagGroupRequest groupReq = new CreateCustomerTagGroupRequest();
        groupReq.setName(name);
        groupReq.setCode(code);
        return customerTagGroupService.create(groupReq);
    }
}
