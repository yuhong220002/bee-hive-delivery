package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.dto.AiProviderAuthCreateRequest;
import com.xiaoyi.aimodel.dto.AiProviderAuthResponse;
import com.xiaoyi.aimodel.dto.AiProviderAuthUpdateRequest;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.enums.AiConfigStatus;
import com.xiaoyi.aimodel.enums.AiProviderAuthType;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiProviderAuthConflictException;
import com.xiaoyi.aimodel.exception.AiProviderAuthNotFoundException;
import com.xiaoyi.aimodel.repository.AiProviderAuthRepository;
import com.xiaoyi.aimodel.service.AiConfigChangedEvent;
import com.xiaoyi.aimodel.service.AiProviderAuthService;
import com.xiaoyi.aimodel.service.AiProviderService;
import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import io.micronaut.context.event.ApplicationEventPublisher;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiProviderAuthServiceTest {

    @Mock
    private AiProviderAuthRepository providerAuthRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private AiProviderService providerService;
    @Mock
    private ApplicationEventPublisher<AiConfigChangedEvent> eventPublisher;
    @Mock
    private AuditService auditService;
    @Mock
    private EntityManager entityManager;
    @Mock
    private Query nativeQuery;

    private AiProviderAuthService providerAuthService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                @SuppressWarnings("unchecked")
                Supplier<Object> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        providerAuthService = new AiProviderAuthService(
            providerAuthRepository, tenantContextAccessor, providerService,
            eventPublisher, auditService, entityManager);
    }

    @Test
    void create_shouldThrowWhenNonSystemTenant() {
        assertThrows(AiPermissionDeniedException.class, () ->
            providerAuthService.create("tenant-a",
                new AiProviderAuthCreateRequest("openai", AiProviderAuthType.API_KEY, "sk-xxx", null)));
    }

    @Test
    void create_shouldThrowWhenDuplicate() {
        when(providerAuthRepository.findByTenantIdAndProviderCodeAndAuthType(
            "system", "openai", AiProviderAuthType.API_KEY))
            .thenReturn(Optional.of(new AiProviderAuth()));
        assertThrows(AiProviderAuthConflictException.class, () ->
            providerAuthService.create("system",
                new AiProviderAuthCreateRequest("openai", AiProviderAuthType.API_KEY, "sk-xxx", null)));
    }

    @Test
    void create_shouldSucceedAndPublishEvent() {
        when(providerService.getSystemProvider("openai")).thenReturn(null);
        when(providerAuthRepository.findByTenantIdAndProviderCodeAndAuthType(
            "system", "openai", AiProviderAuthType.API_KEY))
            .thenReturn(Optional.empty());
        when(providerAuthRepository.save(any(AiProviderAuth.class))).thenAnswer(i -> i.getArgument(0));

        AiProviderAuth result = providerAuthService.create("system",
            new AiProviderAuthCreateRequest("openai", AiProviderAuthType.API_KEY, "sk-xxx", "test desc"));

        assertNotNull(result);
        assertEquals("openai", result.getProviderCode());
        assertEquals(AiProviderAuthType.API_KEY, result.getAuthType());
        assertEquals("sk-xxx", result.getAuthPayload());
        assertEquals(AiConfigStatus.ENABLED, result.getStatus());
        verify(eventPublisher).publishEvent(any(AiConfigChangedEvent.class));
        verify(auditService).record(eq("system"), eq("TENANT"), any(), eq("AI_PROVIDER_AUTH"), anyString(), eq("SUCCESS"), any(), any());
    }

    @Test
    void create_shouldSetDefaultStatusEnabled() {
        when(providerService.getSystemProvider("openai")).thenReturn(null);
        when(providerAuthRepository.findByTenantIdAndProviderCodeAndAuthType(
            "system", "openai", AiProviderAuthType.API_KEY))
            .thenReturn(Optional.empty());
        when(providerAuthRepository.save(any(AiProviderAuth.class))).thenAnswer(i -> i.getArgument(0));

        AiProviderAuth result = providerAuthService.create("system",
            new AiProviderAuthCreateRequest("openai", AiProviderAuthType.API_KEY, "sk-xxx", null));

        assertEquals(AiConfigStatus.ENABLED, result.getStatus());
    }

    @Test
    void listMasked_shouldReturnMaskedResponsesFromEntityManager() {
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.setParameter(eq("tenantId"), eq("system"))).thenReturn(nativeQuery);
        when(nativeQuery.getResultList()).thenReturn(Collections.singletonList(
            new Object[]{"id1", "system", "openai", "API_KEY", "xyz4", "ENABLED", "desc", null, null}
        ));

        List<AiProviderAuthResponse> result = providerAuthService.listMasked("system");

        assertEquals(1, result.size());
        assertEquals("openai", result.get(0).providerCode());
        assertEquals("xyz4", result.get(0).authPayloadMasked());
        assertEquals(AiProviderAuthType.API_KEY, result.get(0).authType());
        assertEquals(AiConfigStatus.ENABLED, result.get(0).status());
    }

    @Test
    void listMasked_shouldHandleShortPayload() {
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.setParameter(eq("tenantId"), eq("system"))).thenReturn(nativeQuery);
        when(nativeQuery.getResultList()).thenReturn(Collections.singletonList(
            new Object[]{"id2", "system", "deepseek", "API_KEY", "****", "DISABLED", null, null, null}
        ));

        List<AiProviderAuthResponse> result = providerAuthService.listMasked("system");

        assertEquals(1, result.size());
        assertEquals("****", result.get(0).authPayloadMasked());
        assertEquals(AiConfigStatus.DISABLED, result.get(0).status());
    }

    @Test
    void listMasked_shouldReturnEmptyListWhenNoRecords() {
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(nativeQuery.setParameter(eq("tenantId"), eq("system"))).thenReturn(nativeQuery);
        when(nativeQuery.getResultList()).thenReturn(Collections.emptyList());

        List<AiProviderAuthResponse> result = providerAuthService.listMasked("system");

        assertTrue(result.isEmpty());
    }

    @Test
    void update_shouldThrowWhenNotFound() {
        when(providerAuthRepository.findByIdAndTenantId("nonexistent", "system"))
            .thenReturn(Optional.empty());
        assertThrows(AiProviderAuthNotFoundException.class, () ->
            providerAuthService.update("system", "nonexistent",
                new AiProviderAuthUpdateRequest("new-key", "new desc")));
    }

    @Test
    void updateStatus_shouldToggleStatus() {
        AiProviderAuth auth = new AiProviderAuth();
        auth.setId("auth-1");
        auth.setTenantId("system");
        auth.setProviderCode("openai");
        auth.setStatus(AiConfigStatus.ENABLED);

        when(providerAuthRepository.findByIdAndTenantId("auth-1", "system"))
            .thenReturn(Optional.of(auth));
        when(providerAuthRepository.update(any(AiProviderAuth.class))).thenAnswer(i -> i.getArgument(0));

        AiProviderAuth result = providerAuthService.updateStatus("system", "auth-1", AiConfigStatus.DISABLED);

        assertEquals(AiConfigStatus.DISABLED, result.getStatus());
    }

    @Test
    void findEnabledAuthWithFallback_shouldReturnTenantAuthFirst() {
        AiProviderAuth tenantAuth = new AiProviderAuth();
        tenantAuth.setProviderCode("openai");
        tenantAuth.setStatus(AiConfigStatus.ENABLED);

        when(providerAuthRepository.findByTenantIdAndProviderCodeAndAuthType(
            "tenant-a", "openai", AiProviderAuthType.API_KEY))
            .thenReturn(Optional.of(tenantAuth));

        AiProviderAuth result = providerAuthService.findEnabledAuthWithFallback("tenant-a", "openai");

        assertNotNull(result);
        assertEquals("openai", result.getProviderCode());
        verify(providerAuthRepository).findByTenantIdAndProviderCodeAndAuthType(
            "tenant-a", "openai", AiProviderAuthType.API_KEY);
    }

    @Test
    void findEnabledAuthWithFallback_shouldFallbackToSystemTenant() {
        AiProviderAuth systemAuth = new AiProviderAuth();
        systemAuth.setProviderCode("openai");
        systemAuth.setStatus(AiConfigStatus.ENABLED);

        when(providerAuthRepository.findByTenantIdAndProviderCodeAndAuthType(
            "tenant-a", "openai", AiProviderAuthType.API_KEY))
            .thenReturn(Optional.empty());
        when(providerAuthRepository.findByTenantIdAndProviderCodeAndAuthType(
            "system", "openai", AiProviderAuthType.API_KEY))
            .thenReturn(Optional.of(systemAuth));

        AiProviderAuth result = providerAuthService.findEnabledAuthWithFallback("tenant-a", "openai");

        assertNotNull(result);
        assertEquals("openai", result.getProviderCode());
    }
}
