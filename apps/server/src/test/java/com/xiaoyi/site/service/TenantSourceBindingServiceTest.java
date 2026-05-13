package com.xiaoyi.site.service;

import com.xiaoyi.site.entity.TenantSourceBinding;
import com.xiaoyi.site.repository.TenantSourceBindingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TenantSourceBindingServiceTest {

    @Mock
    private TenantSourceBindingRepository tenantSourceBindingRepository;

    private TenantSourceBindingService tenantSourceBindingService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        tenantSourceBindingService = new TenantSourceBindingService(tenantSourceBindingRepository);
    }

    @Test
    void createBinding_shouldCreateWhenNotExists() {
        when(tenantSourceBindingRepository.findByRegistrationInviteId("ri-001")).thenReturn(Optional.empty());
        when(tenantSourceBindingRepository.save(any(TenantSourceBinding.class))).thenAnswer(i -> i.getArgument(0));

        TenantSourceBinding result = tenantSourceBindingService.createBinding("tenant-001", "ri-001");

        assertNotNull(result);
        assertEquals("tenant-001", result.getTenantId());
        assertEquals("ri-001", result.getRegistrationInviteId());
    }

    @Test
    void createBinding_shouldRejectWhenAlreadyExists() {
        when(tenantSourceBindingRepository.findByRegistrationInviteId("ri-001")).thenReturn(Optional.of(new TenantSourceBinding()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            tenantSourceBindingService.createBinding("tenant-001", "ri-001")
        );

        assertEquals("该来源已完成注册", ex.getMessage());
        verify(tenantSourceBindingRepository, never()).save(any(TenantSourceBinding.class));
    }

    @Test
    void findByMethods_shouldReturnEmptyForBlankInput() {
        assertEquals(Optional.empty(), tenantSourceBindingService.findByTenantId(" "));
        assertEquals(Optional.empty(), tenantSourceBindingService.findByRegistrationInviteId(" "));
    }
}
