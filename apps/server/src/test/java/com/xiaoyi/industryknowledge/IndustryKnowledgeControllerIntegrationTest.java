package com.xiaoyi.industryknowledge;

import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class IndustryKnowledgeControllerIntegrationTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Test
    void createListUpdateDetailDeleteShouldWorkThroughHttpEndpoints() {
        String tenantId = TenantConstants.SYSTEM_TENANT_ID;
        String token = loginToken();

        HttpRequest<?> createRequest = HttpRequest.POST(
            "/api/admin/v1/industry-knowledge",
            Map.of("question", "这款精华适合什么肤质？", "answer", "适合干性至混合性肌肤")
        )
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpResponse<Map> createResponse = client.toBlocking().exchange(createRequest, Map.class);
        assertEquals(201, createResponse.code());

        Map<?, ?> createdBody = createResponse.body();
        Map<?, ?> createdData = (Map<?, ?>) createdBody.get("data");
        String knowledgeId = createdData.get("id").toString();
        assertEquals("这款精华适合什么肤质？", createdData.get("question"));

        HttpRequest<?> listRequest = HttpRequest.GET("/api/admin/v1/industry-knowledge")
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpResponse<Map> listResponse = client.toBlocking().exchange(listRequest, Map.class);
        assertEquals(200, listResponse.code());
        List<?> listData = (List<?>) listResponse.body().get("data");
        assertTrue(listData.stream().anyMatch(item -> knowledgeId.equals(((Map<?, ?>) item).get("id"))));

        HttpRequest<?> updateRequest = HttpRequest.PUT(
            "/api/admin/v1/industry-knowledge/" + knowledgeId,
            Map.of("question", "孕期可以用吗？", "answer", "建议使用孕妇专用温和系列")
        )
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpResponse<Map> updateResponse = client.toBlocking().exchange(updateRequest, Map.class);
        assertEquals(200, updateResponse.code());
        Map<?, ?> updatedData = (Map<?, ?>) updateResponse.body().get("data");
        assertEquals("孕期可以用吗？", updatedData.get("question"));

        HttpRequest<?> detailRequest = HttpRequest.GET("/api/admin/v1/industry-knowledge/" + knowledgeId)
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpResponse<Map> detailResponse = client.toBlocking().exchange(detailRequest, Map.class);
        assertEquals(200, detailResponse.code());
        Map<?, ?> detailData = (Map<?, ?>) detailResponse.body().get("data");
        assertEquals("建议使用孕妇专用温和系列", detailData.get("answer"));

        HttpRequest<?> deleteRequest = HttpRequest.DELETE("/api/admin/v1/industry-knowledge/" + knowledgeId)
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpResponse<Map> deleteResponse = client.toBlocking().exchange(deleteRequest, Map.class);
        assertEquals(200, deleteResponse.code());

        HttpRequest<?> missingDetailRequest = HttpRequest.GET("/api/admin/v1/industry-knowledge/" + knowledgeId)
            .header(TenantConstants.TENANT_HEADER, tenantId)
            .bearerAuth(token);
        HttpClientResponseException exception = assertThrows(
            HttpClientResponseException.class,
            () -> client.toBlocking().exchange(missingDetailRequest, Map.class)
        );
        assertEquals(404, exception.getStatus().getCode());
    }

    private String loginToken() {
        HttpResponse<Map> response = client.toBlocking().exchange(
            HttpRequest.POST("/api/admin/v1/auth/login", Map.of("username", "admin", "password", "admin123")),
            Map.class
        );
        Map<?, ?> data = (Map<?, ?>) response.body().get("data");
        return data.get("token").toString();
    }
}
