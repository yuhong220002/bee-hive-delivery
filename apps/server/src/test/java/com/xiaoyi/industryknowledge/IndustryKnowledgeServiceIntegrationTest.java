package com.xiaoyi.industryknowledge;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.industryknowledge.dto.CreateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.dto.UpdateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.exception.IndustryKnowledgeNotFoundException;
import com.xiaoyi.industryknowledge.service.IndustryKnowledgeService;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@MicronautTest(transactional = false)
class IndustryKnowledgeServiceIntegrationTest {

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Inject
    IndustryKnowledgeService industryKnowledgeService;

    @Test
    void createUpdateDeleteShouldRespectTenantIsolation() {
        var created = industryKnowledgeService.create(
            "tenant-a",
            new CreateIndustryKnowledgeRequest("这款精华适合什么肤质？", "适合干性至混合性肌肤"),
            "alice"
        );

        int tenantAListSize = tenantContextAccessor.withTenantId("tenant-a", () -> industryKnowledgeService.list().size());
        assertEquals(1, tenantAListSize);

        var updated = industryKnowledgeService.update(
            "tenant-a",
            created.getId(),
            new UpdateIndustryKnowledgeRequest("孕期可以用吗？", "建议使用孕妇专用温和系列"),
            "alice"
        );
        assertEquals("孕期可以用吗？", updated.getQuestion());

        assertThrows(
            IndustryKnowledgeNotFoundException.class,
            () -> tenantContextAccessor.withTenantId("tenant-b", () -> industryKnowledgeService.detail(created.getId()))
        );

        industryKnowledgeService.delete("tenant-a", created.getId(), "alice");

        assertThrows(
            IndustryKnowledgeNotFoundException.class,
            () -> tenantContextAccessor.withTenantId("tenant-a", () -> industryKnowledgeService.detail(created.getId()))
        );
    }
}
