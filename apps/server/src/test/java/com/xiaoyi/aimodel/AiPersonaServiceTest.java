package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.AiPersonaCreateRequest;
import com.xiaoyi.aimodel.dto.AiPersonaUpdateRequest;
import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.repository.AiPersonaRepository;
import com.xiaoyi.aimodel.service.AiPersonaService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiPersonaServiceTest {

    @Mock
    private AiPersonaRepository personaRepository;

    @Mock
    private TenantContextAccessor tenantContextAccessor;

    @Mock
    private AuditService auditService;

    private AiPersonaService personaService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        personaService = new AiPersonaService(personaRepository, tenantContextAccessor, auditService);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class))).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(1);
            return supplier.get();
        });
    }

    @Test
    void listWithoutCategoryUsesTenantOnlyQuery() {
        AiPersona persona = buildPersona();
        when(personaRepository.findByTenantId(TenantConstants.SYSTEM_TENANT_ID)).thenReturn(List.of(persona));

        List<AiPersona> result = personaService.list(null);

        assertEquals(1, result.size());
        verify(personaRepository).findByTenantId(TenantConstants.SYSTEM_TENANT_ID);
        verify(personaRepository, never()).findByTenantIdAndCategory(anyString(), any());
    }

    @Test
    void listWithCategoryUsesTenantAndCategoryQuery() {
        AiPersona persona = buildPersona();
        when(personaRepository.findByTenantIdAndCategory(TenantConstants.SYSTEM_TENANT_ID, AiConfigCategory.SYS_PRESET))
            .thenReturn(List.of(persona));

        List<AiPersona> result = personaService.list(AiConfigCategory.SYS_PRESET);

        assertEquals(1, result.size());
        verify(personaRepository).findByTenantIdAndCategory(TenantConstants.SYSTEM_TENANT_ID, AiConfigCategory.SYS_PRESET);
        verify(personaRepository, never()).findByTenantId(anyString());
    }

    @Test
    void createPersistsRequiredCategory() {
        when(personaRepository.existsByPersonaCodeAndTenantId("persona-code", TenantConstants.SYSTEM_TENANT_ID)).thenReturn(false);
        when(personaRepository.save(any(AiPersona.class))).thenAnswer(invocation -> {
            AiPersona persona = invocation.getArgument(0);
            persona.setId("persona-1");
            return persona;
        });

        AiPersona created = personaService.create(
            TenantConstants.SYSTEM_TENANT_ID,
            new AiPersonaCreateRequest(
                "persona-code",
                "创建名称",
                "sys",
                null,
                null,
                null,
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
        when(personaRepository.existsByPersonaCodeAndTenantId("persona-null-category", TenantConstants.SYSTEM_TENANT_ID)).thenReturn(false);
        when(personaRepository.save(any(AiPersona.class))).thenAnswer(invocation -> {
            AiPersona persona = invocation.getArgument(0);
            persona.setId("persona-2");
            return persona;
        });

        AiPersona created = personaService.create(
            TenantConstants.SYSTEM_TENANT_ID,
            new AiPersonaCreateRequest(
                "persona-null-category",
                "未分类人格",
                "sys",
                null,
                null,
                null,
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
        AiPersona persona = buildPersona();
        when(personaRepository.findByIdAndTenantId("persona-1", TenantConstants.SYSTEM_TENANT_ID)).thenReturn(Optional.of(persona));
        when(personaRepository.update(any(AiPersona.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiPersona updated = personaService.update(
            TenantConstants.SYSTEM_TENANT_ID,
            "persona-1",
            new AiPersonaUpdateRequest("更新后", null, null, null, null, null, "desc")
        );

        assertEquals("更新后", updated.getPersonaName());
        assertEquals(AiConfigCategory.SYS_PRESET, updated.getCategory());
    }

    @Test
    void updateAcceptsNullCategoryWithoutOverwritingExistingValue() {
        AiPersona persona = buildPersona();
        when(personaRepository.findByIdAndTenantId("persona-1", TenantConstants.SYSTEM_TENANT_ID)).thenReturn(Optional.of(persona));
        when(personaRepository.update(any(AiPersona.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AiPersona updated = personaService.update(
            TenantConstants.SYSTEM_TENANT_ID,
            "persona-1",
            new AiPersonaUpdateRequest("更新后", "prompt", null, null, null, null, "desc")
        );

        assertEquals("更新后", updated.getPersonaName());
        assertEquals(AiConfigCategory.SYS_PRESET, updated.getCategory());
    }

    private AiPersona buildPersona() {
        AiPersona persona = new AiPersona();
        persona.setId("persona-1");
        persona.setTenantId(TenantConstants.SYSTEM_TENANT_ID);
        persona.setPersonaCode("persona-code");
        persona.setPersonaName("原始名称");
        persona.setCategory(AiConfigCategory.SYS_PRESET);
        persona.setStatus(AiConfigStatus.ENABLED);
        return persona;
    }
}
