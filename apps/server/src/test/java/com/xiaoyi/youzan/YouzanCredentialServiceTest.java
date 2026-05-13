package com.xiaoyi.youzan;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.youzan.dto.YouzanCredentials;
import com.xiaoyi.youzan.entity.YouzanCredential;
import com.xiaoyi.youzan.exception.YouzanCredentialNotFoundException;
import com.xiaoyi.youzan.repository.YouzanCredentialRepository;
import com.xiaoyi.youzan.service.YouzanCredentialService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class YouzanCredentialServiceTest {
    @Mock
    private YouzanCredentialRepository repository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;

    private YouzanCredentialService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            Supplier<Object> supplier = invocation.getArgument(1);
            return supplier.get();
        });
        service = new YouzanCredentialService(repository, tenantContextAccessor);
    }

    @Test
    void getRequiredCredentialsShouldReturnTenantScopedCredentials() {
        YouzanCredential credential = new YouzanCredential();
        credential.setTenantId("tenant-a");
        credential.setClientId("client-id");
        credential.setClientSecret("client-secret");
        credential.setGrantId("grant-id");
        when(repository.findByTenantId("tenant-a")).thenReturn(Optional.of(credential));

        YouzanCredentials result = service.getRequiredCredentials("tenant-a");

        assertEquals("client-id", result.clientId());
        assertEquals("client-secret", result.clientSecret());
        assertEquals("grant-id", result.grantId());
    }

    @Test
    void getCredentialsShouldReturnEmptyWhenTenantHasNoCredentials() {
        when(repository.findByTenantId("tenant-b")).thenReturn(Optional.empty());

        Optional<YouzanCredentials> result = service.getCredentials("tenant-b");

        assertTrue(result.isEmpty());
    }

    @Test
    void getRequiredCredentialsShouldThrowWhenMissing() {
        when(repository.findByTenantId("tenant-c")).thenReturn(Optional.empty());

        assertThrows(YouzanCredentialNotFoundException.class, () -> service.getRequiredCredentials("tenant-c"));
    }
}
