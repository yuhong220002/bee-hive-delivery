package com.xiaoyi.audit;

import com.xiaoyi.audit.entity.AuditLog;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.repository.AuditLogRepository;
import com.xiaoyi.audit.service.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditServiceTest {
    @Mock
    private AuditLogRepository auditLogRepository;

    private AuditService auditService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        auditService = new AuditService(auditLogRepository);
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void recordShouldPopulateResourceFieldsFromTarget() {
        auditService.record("system", "TENANT", AuditAction.INVOKE, "AI_INVOKE", "moonshot-v1-8k", "SUCCESS", null, null);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog saved = captor.getValue();

        assertEquals("AI_INVOKE", saved.getResourceType());
        assertEquals("AI_INVOKE", saved.getTargetType());
        assertEquals("moonshot-v1-8k", saved.getTargetId());
    }
}
