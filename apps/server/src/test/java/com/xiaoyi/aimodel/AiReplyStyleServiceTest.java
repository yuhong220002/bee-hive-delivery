package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.AiReplyStyleCreateRequest;
import com.xiaoyi.aimodel.dto.AiReplyStyleUpdateRequest;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.repository.AiReplyStyleRepository;
import com.xiaoyi.aimodel.service.AiReplyStyleService;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiReplyStyleServiceTest {

    @Mock
    private AiReplyStyleRepository replyStyleRepository;

    @Mock
    private TenantContextAccessor tenantContextAccessor;

    @Mock
    private AuditService auditService;

    private AiReplyStyleService replyStyleService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        replyStyleService = new AiReplyStyleService(replyStyleRepository, tenantContextAccessor, auditService);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class))).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(1);
            return supplier.get();
        });
    }

    @Test
    void listWithoutCategoryUsesTenantOnlyQuery() {
        AiReplyStyle replyStyle = buildReplyStyle();
        when(replyStyleRepository.findByTenantId(TenantConstants.SYSTEM_TENANT_ID)).thenReturn(List.of(replyStyle));

        List<AiReplyStyle> result = replyStyleService.list(null);

        assertEquals(1, result.size());
        verify(replyStyleRepository).findByTenantId(TenantConstants.SYSTEM_TENANT_ID);
        verify(replyStyleRepository, never()).findByTenantIdAndCategory(anyString(), any());
    }

    @Test
    void listWithCategoryUsesTenantAndCategoryQuery() {
        AiReplyStyle replyStyle = buildReplyStyle();
        when(replyStyleRepository.findByTenantIdAndCategory(TenantConstants.SYSTEM_TENANT_ID, AiConfigCategory.SYS_PRESET))
            .thenReturn(List.of(replyStyle));

        List<AiReplyStyle> result = replyStyleService.list(AiConfigCategory.SYS_PRESET);

        assertEquals(1, result.size());
        verify(replyStyleRepository).findByTenantIdAndCategory(TenantConstants.SYSTEM_TENANT_ID, AiConfigCategory.SYS_PRESET);
        verify(replyStyleRepository, never()).findByTenantId(anyString());
    }

    @Test
    void createPersistsRequiredCategory() {
        when(replyStyleRepository.existsByStyleCodeAndTenantId("style-code", TenantConstants.SYSTEM_TENANT_ID)).thenReturn(false);
        when(replyStyleRepository.save(any(AiReplyStyle.class))).thenAnswer(invocation -> {
            AiReplyStyle replyStyle = invocation.getArgument(0);
            replyStyle.setId("style-1");
            return replyStyle;
        });

        AiReplyStyle created = replyStyleService.create(
            TenantConstants.SYSTEM_TENANT_ID,
            new AiReplyStyleCreateRequest(
                "style-code",
                "创建名称",
                "prompt",
                AiConfigCategory.SYS_PRESET,
                "desc"
            )
        );

        assertNotNull(created.getId());
        assertEquals(AiConfigCategory.SYS_PRESET, created.getCategory());
        assertEquals(AiConfigStatus.ENABLED, created.getStatus());
    }

    @Test
    void createAllowsNullCategory() {
        when(replyStyleRepository.existsByStyleCodeAndTenantId("style-null-category", TenantConstants.SYSTEM_TENANT_ID)).thenReturn(false);
        when(replyStyleRepository.save(any(AiReplyStyle.class))).thenAnswer(invocation -> {
            AiReplyStyle replyStyle = invocation.getArgument(0);
            replyStyle.setId("style-2");
            return replyStyle;
        });

        AiReplyStyle created = replyStyleService.create(
            TenantConstants.SYSTEM_TENANT_ID,
            new AiReplyStyleCreateRequest(
                "style-null-category",
                "未分类风格",
                "prompt",
                null,
                "desc"
            )
        );

        assertNotNull(created.getId());
        assertEquals(null, created.getCategory());
        assertEquals(AiConfigStatus.ENABLED, created.getStatus());
    }

    @Test
    void updateWithoutCategoryKeepsExistingCategory() {
        AiReplyStyle replyStyle = buildReplyStyle();
        when(replyStyleRepository.findByIdAndTenantId("style-1", TenantConstants.SYSTEM_TENANT_ID)).thenReturn(Optional.of(replyStyle));
        when(replyStyleRepository.update(any(AiReplyStyle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiReplyStyle updated = replyStyleService.update(
            TenantConstants.SYSTEM_TENANT_ID,
            "style-1",
            new AiReplyStyleUpdateRequest("更新后", null, null, "desc")
        );

        assertEquals("更新后", updated.getStyleName());
        assertEquals(AiConfigCategory.SYS_PRESET, updated.getCategory());
    }

    @Test
    void updateAcceptsNullCategoryWithoutOverwritingExistingValue() {
        AiReplyStyle replyStyle = buildReplyStyle();
        when(replyStyleRepository.findByIdAndTenantId("style-1", TenantConstants.SYSTEM_TENANT_ID)).thenReturn(Optional.of(replyStyle));
        when(replyStyleRepository.update(any(AiReplyStyle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiReplyStyle updated = replyStyleService.update(
            TenantConstants.SYSTEM_TENANT_ID,
            "style-1",
            new AiReplyStyleUpdateRequest("更新后", "updated prompt", null, "desc")
        );

        assertEquals("更新后", updated.getStyleName());
        assertEquals(AiConfigCategory.SYS_PRESET, updated.getCategory());
    }

    private AiReplyStyle buildReplyStyle() {
        AiReplyStyle replyStyle = new AiReplyStyle();
        replyStyle.setId("style-1");
        replyStyle.setTenantId(TenantConstants.SYSTEM_TENANT_ID);
        replyStyle.setStyleCode("style-code");
        replyStyle.setStyleName("原始名称");
        replyStyle.setStylePrompt("prompt");
        replyStyle.setCategory(AiConfigCategory.SYS_PRESET);
        replyStyle.setStatus(AiConfigStatus.ENABLED);
        return replyStyle;
    }
}
