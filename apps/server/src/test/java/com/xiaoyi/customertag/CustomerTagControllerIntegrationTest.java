package com.xiaoyi.customertag;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customerasset.dto.CreateCustomerAssetRequest;
import com.xiaoyi.customerasset.entity.CustomerAsset;
import com.xiaoyi.customerasset.service.CustomerAssetService;
import com.xiaoyi.customertag.dto.CreateCustomerTagGroupRequest;
import com.xiaoyi.customertag.dto.CreateCustomerTagRequest;
import com.xiaoyi.customertag.entity.CustomerTag;
import com.xiaoyi.customertag.service.CustomerTagGroupService;
import com.xiaoyi.customertag.service.CustomerTagService;
import io.micronaut.http.HttpMethod;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest(transactional = false)
class CustomerTagControllerIntegrationTest {
    @Inject @Client("/") HttpClient client;
    @Inject TenantContextAccessor tenantContextAccessor;
    @Inject CustomerAssetService customerAssetService;
    @Inject CustomerTagGroupService customerTagGroupService;
    @Inject CustomerTagService customerTagService;

    @Test
    void listWithInvalidGroupIdReturns400() {
        String tenantId = TenantConstants.SYSTEM_TENANT_ID;
        String token = loginToken();
        String longGroupId = "g".repeat(65);
        HttpRequest<?> request = HttpRequest.GET("/api/v1/customer-tags?groupId=" + longGroupId)
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpClientResponseException ex = assertThrows(HttpClientResponseException.class, () -> client.toBlocking().exchange(request, Map.class));
        assertEquals(400, ex.getStatus().getCode());
    }

    @Test
    void assignAndUnassignWithoutBodyShouldSucceed() {
        String tenantId = TenantConstants.SYSTEM_TENANT_ID;
        String token = loginToken();
        CustomerAsset asset = createAsset(tenantId);
        CustomerTag tag = createTag(tenantId);

        HttpRequest<?> assign = HttpRequest.create(HttpMethod.POST, "/api/v1/customer-assets/" + asset.getId() + "/tags/" + tag.getId())
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpResponse<Map> assignResponse = client.toBlocking().exchange(assign, Map.class);
        assertEquals(200, assignResponse.code());

        HttpRequest<?> unassign = HttpRequest.DELETE("/api/v1/customer-assets/" + asset.getId() + "/tags/" + tag.getId())
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpResponse<Map> unassignResponse = client.toBlocking().exchange(unassign, Map.class);
        assertEquals(200, unassignResponse.code());
    }

    private String loginToken() {
        HttpResponse<Map> response = client.toBlocking().exchange(HttpRequest.POST("/api/admin/v1/auth/login", Map.of("username", "admin", "password", "admin123")), Map.class);
        Map<?, ?> data = (Map<?, ?>) response.body().get("data");
        return data.get("token").toString();
    }

    private CustomerAsset createAsset(String tenantId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerAssetRequest req = new CreateCustomerAssetRequest();
            req.setDisplayName("asset-" + UlidCreator.getUlid());
            req.setMobile("138" + UlidCreator.getUlid().toString().substring(0, 8));
            return customerAssetService.create(req);
        });
    }

    private CustomerTag createTag(String tenantId) {
        return tenantContextAccessor.withTenantId(tenantId, () -> {
            CreateCustomerTagGroupRequest groupReq = new CreateCustomerTagGroupRequest();
            groupReq.setName("Group-" + UlidCreator.getUlid());
            groupReq.setCode("group-" + UlidCreator.getUlid().toString().toLowerCase());
            var group = customerTagGroupService.create(groupReq);
            CreateCustomerTagRequest tagReq = new CreateCustomerTagRequest();
            tagReq.setGroupId(group.getId());
            tagReq.setName("Tag-" + UlidCreator.getUlid());
            tagReq.setCode("tag-" + UlidCreator.getUlid().toString().toLowerCase());
            tagReq.setSourceType("manual");
            tagReq.setEnabled(true);
            return customerTagService.create(tagReq);
        });
    }
}
