package com.xiaoyi.aimodel;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.aimodel.dto.AiPersonaCreateRequest;
import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MutableHttpRequest;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class AiPersonaControllerTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    com.xiaoyi.aimodel.service.AiPersonaService personaService;

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Test
    void listWithoutCategoryReturnsAllSystemPersonas() {
        String token = loginToken();
        String firstCode = uniqueCode("list-all-a");
        String secondCode = uniqueCode("list-all-b");
        createPersona(firstCode, "列表兼容 A");
        createPersona(secondCode, "列表兼容 B");

        HttpRequest<?> request = authorized(HttpRequest.GET("/api/v1/ai/personas"), token);
        HttpResponse<Map> response = client.toBlocking().exchange(request, Map.class);

        Set<String> returnedCodes = extractPersonaCodes(response.body());
        assertTrue(returnedCodes.contains(firstCode));
        assertTrue(returnedCodes.contains(secondCode));
    }

    @Test
    void listWithCategoryReturnsSysPresetPersonas() {
        String token = loginToken();
        String code = uniqueCode("list-category");
        createPersona(code, "分类过滤");

        HttpRequest<?> request = authorized(HttpRequest.GET("/api/v1/ai/personas?category=SYS_PRESET"), token);
        HttpResponse<Map> response = client.toBlocking().exchange(request, Map.class);

        List<Map<String, Object>> personas = extractPersonas(response.body());
        Map<String, Object> target = personas.stream()
            .filter(item -> code.equals(item.get("personaCode")))
            .findFirst()
            .orElseThrow();
        assertEquals("SYS_PRESET", target.get("category"));
    }

    @Test
    void invalidCategoryQueryReturns400() {
        String token = loginToken();
        HttpRequest<?> request = authorized(HttpRequest.GET("/api/v1/ai/personas?category=NOT_EXISTS"), token);

        HttpClientResponseException ex = assertThrows(
            HttpClientResponseException.class,
            () -> client.toBlocking().exchange(request, Map.class)
        );

        assertEquals(400, ex.getStatus().getCode());
    }

    @Test
    void createReturnsCategory() {
        String token = loginToken();
        HttpRequest<?> request = authorized(
            HttpRequest.POST(
                "/api/v1/ai/personas",
                Map.of(
                    "personaCode", uniqueCode("create"),
                    "personaName", "创建分类",
                    "systemPrompt", "sys",
                    "category", "SYS_PRESET",
                    "description", "desc"
                )
            ),
            token
        );

        HttpResponse<Map> response = client.toBlocking().exchange(request, Map.class);
        Map<String, Object> data = extractData(response.body());

        assertEquals(201, response.code());
        assertEquals("SYS_PRESET", data.get("category"));
    }

    @Test
    void createAllowsMissingCategory() {
        String token = loginToken();
        HttpRequest<?> request = authorized(
            HttpRequest.POST(
                "/api/v1/ai/personas",
                Map.of(
                    "personaCode", uniqueCode("create-null-category"),
                    "personaName", "未分类创建",
                    "systemPrompt", "sys",
                    "description", "desc"
                )
            ),
            token
        );

        HttpResponse<Map> response = client.toBlocking().exchange(request, Map.class);
        Map<String, Object> data = extractData(response.body());

        assertEquals(201, response.code());
        assertEquals(null, data.get("category"));
    }

    @Test
    void updateReturnsCategory() {
        String token = loginToken();
        AiPersona persona = createPersona(uniqueCode("update"), "更新前名称");

        HttpRequest<?> request = authorized(
            HttpRequest.PUT(
                "/api/v1/ai/personas/" + persona.getId(),
                Map.of(
                    "personaName", "更新后名称",
                    "category", "SYS_PRESET",
                    "description", "updated"
                )
            ),
            token
        );

        HttpResponse<Map> response = client.toBlocking().exchange(request, Map.class);
        Map<String, Object> data = extractData(response.body());

        assertEquals(200, response.code());
        assertEquals("更新后名称", data.get("personaName"));
        assertEquals("SYS_PRESET", data.get("category"));
    }

    @Test
    void updateAcceptsNullCategory() {
        String token = loginToken();
        AiPersona persona = tenantContextAccessor.withTenantId(
            TenantConstants.SYSTEM_TENANT_ID,
            () -> personaService.create(
                TenantConstants.SYSTEM_TENANT_ID,
                new AiPersonaCreateRequest(uniqueCode("update-null-category"), "更新前名称", "system prompt", null, null, null, null, "test")
            )
        );
        Map<String, Object> payload = new HashMap<>();
        payload.put("personaName", "更新后名称");
        payload.put("category", null);
        payload.put("description", "updated");

        HttpRequest<?> request = authorized(
            HttpRequest.PUT("/api/v1/ai/personas/" + persona.getId(), payload),
            token
        );

        HttpResponse<Map> response = client.toBlocking().exchange(request, Map.class);
        Map<String, Object> data = extractData(response.body());

        assertEquals(200, response.code());
        assertEquals("更新后名称", data.get("personaName"));
        assertEquals(null, data.get("category"));
    }

    private AiPersona createPersona(String code, String name) {
        return tenantContextAccessor.withTenantId(
            TenantConstants.SYSTEM_TENANT_ID,
            () -> personaService.create(
                TenantConstants.SYSTEM_TENANT_ID,
                new AiPersonaCreateRequest(code, name, "system prompt", null, null, null, AiConfigCategory.SYS_PRESET, "test")
            )
        );
    }

    private MutableHttpRequest<?> authorized(MutableHttpRequest<?> request, String token) {
        return request
            .header(TenantConstants.TENANT_HEADER, TenantConstants.SYSTEM_TENANT_ID)
            .bearerAuth(token);
    }

    private String loginToken() {
        HttpResponse<Map> response = client.toBlocking().exchange(
            HttpRequest.POST("/api/admin/v1/auth/login", Map.of("username", "admin", "password", "admin123")),
            Map.class
        );
        return extractData(response.body()).get("token").toString();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractPersonas(Map body) {
        return (List<Map<String, Object>>) body.get("data");
    }

    private Set<String> extractPersonaCodes(Map body) {
        return extractPersonas(body).stream()
            .map(item -> item.get("personaCode").toString())
            .collect(Collectors.toSet());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractData(Map body) {
        return (Map<String, Object>) body.get("data");
    }

    private String uniqueCode(String prefix) {
        return prefix + "-" + UlidCreator.getUlid().toString().toLowerCase();
    }
}
