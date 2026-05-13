package com.xiaoyi.aiproduct;

import com.xiaoyi.aiproduct.dto.CreateAiProductRequest;
import com.xiaoyi.aiproduct.entity.AiProduct;
import com.xiaoyi.aiproduct.exception.AiProductNotFoundException;
import com.xiaoyi.aiproduct.service.AiProductService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@MicronautTest(transactional = false)
class AiProductServiceIntegrationTest {

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Inject
    AiProductService aiProductService;

    @Test
    void createAndReadShouldRespectTenantIsolation() {
        AiProduct created = aiProductService.create("tenant-a", new CreateAiProductRequest(
            "精华液",
            "补水保湿",
            null,
            null,
            null,
            new BigDecimal("299"),
            new BigDecimal("199"),
            "https://example.com/p/1",
            List.of("补水")
        ));

        int tenantAListSize = tenantContextAccessor.withTenantId("tenant-a", () -> aiProductService.list(null, null).size());
        assertEquals(1, tenantAListSize);

        assertThrows(
            AiProductNotFoundException.class,
            () -> tenantContextAccessor.withTenantId("tenant-b", () -> aiProductService.detail(created.getId()))
        );
    }
}
