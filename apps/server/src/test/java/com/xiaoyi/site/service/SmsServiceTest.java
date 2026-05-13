package com.xiaoyi.site.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.site.entity.SmsVerificationCode;
import com.xiaoyi.site.repository.SmsVerificationCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SmsServiceTest {

    @Mock
    private SmsVerificationCodeRepository smsRepository;
    @Mock
    private SmsConfigService smsConfigService;
    @Mock
    private TencentSmsClient tencentSmsClient;
    @Mock
    private TenantContextAccessor tenantContextAccessor;

    private SmsService smsService;
    private SmsConfigService.SmsConfig smsConfig;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        smsConfig = new SmsConfigService.SmsConfig(
            "secret-id",
            "secret-key",
            "sdk-app-id",
            "sign-name",
            "template-id",
            "ap-guangzhou"
        );
        when(tenantContextAccessor.getTenantIdOrSystem()).thenReturn("tenant-001");
        smsService = newSmsService(true);
    }

    private SmsService newSmsService(boolean dryRun) {
        return new SmsService(smsRepository, smsConfigService, tencentSmsClient, tenantContextAccessor, dryRun);
    }

    private void allowSendChecks() {
        when(smsRepository.countBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(0);
        when(smsRepository.findBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(Collections.emptyList());
        when(smsRepository.findByPhoneOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(Collections.emptyList());
        when(smsRepository.countByPhoneAndCreatedTimeAfter(eq("13800138000"), any(LocalDateTime.class)))
            .thenReturn(0);
    }

    @Test
    void sendCode_shouldSendAndPersistWhenRealSendSucceeds() {
        smsService = newSmsService(false);
        allowSendChecks();
        when(smsConfigService.getConfig("tenant-001")).thenReturn(smsConfig);
        when(smsRepository.save(any(SmsVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String code = smsService.sendCode("13800138000", "1.1.1.1");

        assertNotNull(code);
        assertEquals(6, code.length());
        verify(tenantContextAccessor).getTenantIdOrSystem();
        verify(smsConfigService).getConfig("tenant-001");
        verify(tencentSmsClient).send(eq(smsConfig), eq("13800138000"), argThat(params -> params.size() == 2 && params.get(0).equals(code) && params.get(1).equals("5")));

        ArgumentCaptor<SmsVerificationCode> captor = ArgumentCaptor.forClass(SmsVerificationCode.class);
        verify(smsRepository).save(captor.capture());
        SmsVerificationCode saved = captor.getValue();
        assertEquals("13800138000", saved.getPhone());
        assertEquals("1.1.1.1", saved.getSourceId());
        assertEquals(code, saved.getCode());
        assertFalse(saved.isUsed());
        assertNotNull(saved.getExpiresAt());
    }

    @Test
    void sendCode_shouldPersistWhenDryRunSkipsConfigLookup() {
        smsService = newSmsService(true);
        allowSendChecks();
        when(smsRepository.save(any(SmsVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String code = smsService.sendCode("13800138000", "1.1.1.1");

        assertNotNull(code);
        verifyNoInteractions(smsConfigService);
        verifyNoInteractions(tencentSmsClient);
        verify(smsRepository).save(any(SmsVerificationCode.class));
    }

    @Test
    void sendCode_shouldUseCurrentTenantConfigWhenRealSend() {
        smsService = newSmsService(false);
        allowSendChecks();
        SmsConfigService.SmsConfig tenantConfig = new SmsConfigService.SmsConfig(
            "tenant-secret-id",
            "tenant-secret-key",
            "tenant-sdk-app-id",
            "tenant-sign-name",
            "tenant-template-id",
            "ap-shanghai"
        );
        when(tenantContextAccessor.getTenantIdOrSystem()).thenReturn("tenant-002");
        when(smsConfigService.getConfig("tenant-002")).thenReturn(tenantConfig);
        when(smsRepository.save(any(SmsVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String code = smsService.sendCode("13800138000", "1.1.1.1");

        assertNotNull(code);
        verify(tenantContextAccessor).getTenantIdOrSystem();
        verify(smsConfigService).getConfig("tenant-002");
        verify(tencentSmsClient).send(tenantConfig, "13800138000", List.of(code, "5"));
    }

    @Test
    void sendCode_shouldUseSystemConfigWhenNoTenantContext() {
        smsService = newSmsService(false);
        allowSendChecks();
        when(tenantContextAccessor.getTenantIdOrSystem()).thenReturn("system");
        when(smsConfigService.getConfig("system")).thenReturn(smsConfig);
        when(smsRepository.save(any(SmsVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String code = smsService.sendCode("13800138000", "1.1.1.1");

        assertNotNull(code);
        verify(tenantContextAccessor).getTenantIdOrSystem();
        verify(smsConfigService).getConfig("system");
        verify(tencentSmsClient).send(eq(smsConfig), eq("13800138000"), argThat(params -> params.size() == 2 && params.get(0).equals(code) && params.get(1).equals("5")));

        ArgumentCaptor<SmsVerificationCode> captor = ArgumentCaptor.forClass(SmsVerificationCode.class);
        verify(smsRepository).save(captor.capture());
        SmsVerificationCode saved = captor.getValue();
        assertEquals("13800138000", saved.getPhone());
        assertEquals("1.1.1.1", saved.getSourceId());
        assertEquals(code, saved.getCode());
        assertFalse(saved.isUsed());
        assertNotNull(saved.getExpiresAt());
    }

    @Test
    void sendCode_shouldNotPersistWhenConfigLookupFails() {
        smsService = newSmsService(false);
        allowSendChecks();
        when(smsConfigService.getConfig("tenant-001")).thenThrow(new IllegalStateException("租户tenant-001缺少SMS配置: SMS_SECRET_ID"));

        assertThrows(IllegalStateException.class, () -> smsService.sendCode("13800138000", "1.1.1.1"));

        verify(smsConfigService).getConfig("tenant-001");
        verifyNoInteractions(tencentSmsClient);
        verify(smsRepository, never()).save(any());
    }

    @Test
    void sendCode_shouldNotPersistWhenSendFails() {
        smsService = newSmsService(false);
        allowSendChecks();
        when(smsConfigService.getConfig("tenant-001")).thenReturn(smsConfig);
        doThrow(new RuntimeException("短信发送失败: network error"))
            .when(tencentSmsClient)
            .send(eq(smsConfig), eq("13800138000"), any());

        assertThrows(RuntimeException.class, () -> smsService.sendCode("13800138000", "1.1.1.1"));

        verify(smsConfigService).getConfig("tenant-001");
        verify(tencentSmsClient).send(eq(smsConfig), eq("13800138000"), any());
        verify(smsRepository, never()).save(any());
    }

    @Test
    void sendCode_shouldThrowWhenWithinCooldownPeriod() {
        smsService = newSmsService(false);

        SmsVerificationCode recent = new SmsVerificationCode();
        recent.setCreatedTime(LocalDateTime.now().minusSeconds(30));

        when(smsRepository.findByPhoneOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(List.of(recent));
        when(smsRepository.countBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(0);
        when(smsRepository.findBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(Collections.emptyList());

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> smsService.sendCode("13800138000", "1.1.1.1"));

        assertTrue(ex.getMessage().contains("频繁"));
        verifyNoInteractions(smsConfigService);
        verifyNoInteractions(tencentSmsClient);
        verify(smsRepository, never()).save(any());
    }

    @Test
    void sendCode_shouldAllowWhenCooldownPassed() {
        smsService = newSmsService(false);

        SmsVerificationCode recent = new SmsVerificationCode();
        recent.setCreatedTime(LocalDateTime.now().minusSeconds(61));

        when(smsRepository.findByPhoneOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(List.of(recent));
        when(smsRepository.countBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(0);
        when(smsRepository.findBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(Collections.emptyList());
        when(smsRepository.countByPhoneAndCreatedTimeAfter(eq("13800138000"), any(LocalDateTime.class)))
            .thenReturn(0);
        when(smsConfigService.getConfig("tenant-001")).thenReturn(smsConfig);
        when(smsRepository.save(any(SmsVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String code = smsService.sendCode("13800138000", "1.1.1.1");

        assertNotNull(code);
        verify(smsRepository).save(any(SmsVerificationCode.class));
    }

    @Test
    void sendCode_shouldThrowWhenDailyLimitExceeded() {
        smsService = newSmsService(false);

        when(smsRepository.findByPhoneOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(Collections.emptyList());
        when(smsRepository.countBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(0);
        when(smsRepository.findBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(Collections.emptyList());
        when(smsRepository.countByPhoneAndCreatedTimeAfter(eq("13800138000"), any(LocalDateTime.class)))
            .thenReturn(10);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> smsService.sendCode("13800138000", "1.1.1.1"));

        assertTrue(ex.getMessage().contains("上限"));
        verifyNoInteractions(smsConfigService);
        verifyNoInteractions(tencentSmsClient);
        verify(smsRepository, never()).save(any());
    }

    @Test
    void sendCode_shouldAllowWhenBelowDailyLimit() {
        smsService = newSmsService(false);

        when(smsRepository.findByPhoneOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(Collections.emptyList());
        when(smsRepository.countBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(0);
        when(smsRepository.findBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(Collections.emptyList());
        when(smsRepository.countByPhoneAndCreatedTimeAfter(eq("13800138000"), any(LocalDateTime.class)))
            .thenReturn(9);
        when(smsConfigService.getConfig("tenant-001")).thenReturn(smsConfig);
        when(smsRepository.save(any(SmsVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String code = smsService.sendCode("13800138000", "1.1.1.1");

        assertNotNull(code);
        verify(smsRepository).save(any(SmsVerificationCode.class));
    }

    @Test
    void sendCode_shouldGenerate6DigitNumericCode() {
        smsService = newSmsService(true);
        allowSendChecks();
        when(smsConfigService.getConfig("tenant-001")).thenReturn(smsConfig);
        when(smsRepository.save(any(SmsVerificationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String code = smsService.sendCode("13800138000", "1.1.1.1");

        assertTrue(code.matches("\\d{6}"));
    }

    @Test
    void sendCode_shouldThrowWhenSourceRequestTooFrequent() {
        smsService = newSmsService(false);

        when(smsRepository.countBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(5);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> smsService.sendCode("13800138000", "1.1.1.1"));

        assertTrue(ex.getMessage().contains("频繁"));
        verifyNoInteractions(smsConfigService);
        verifyNoInteractions(tencentSmsClient);
        verify(smsRepository, never()).save(any());
    }

    @Test
    void sendCode_shouldThrowWhenSourceUsesTooManyDistinctPhones() {
        smsService = newSmsService(false);

        when(smsRepository.countBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(2);

        SmsVerificationCode p1 = new SmsVerificationCode();
        p1.setPhone("13800138001");
        SmsVerificationCode p2 = new SmsVerificationCode();
        p2.setPhone("13800138002");
        SmsVerificationCode p3 = new SmsVerificationCode();
        p3.setPhone("13800138003");

        when(smsRepository.findBySourceIdAndCreatedTimeAfter(eq("1.1.1.1"), any(LocalDateTime.class)))
            .thenReturn(List.of(p1, p2, p3));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> smsService.sendCode("13800138000", "1.1.1.1"));

        assertTrue(ex.getMessage().contains("频繁"));
        verifyNoInteractions(smsConfigService);
        verifyNoInteractions(tencentSmsClient);
        verify(smsRepository, never()).save(any());
    }

    @Test
    void previewCode_shouldReturnTrueWhenValidCodeWithoutConsume() {
        SmsVerificationCode record = new SmsVerificationCode();
        record.setPhone("13800138000");
        record.setCode("654321");
        record.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        record.setUsed(false);

        when(smsRepository.findByPhoneAndUsedFalseOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(List.of(record));

        assertTrue(smsService.previewCode("13800138000", "654321"));
        assertFalse(record.isUsed());
        verify(smsRepository, never()).update(record);
    }

    @Test
    void previewCode_shouldReturnFalseWhenNoRecords() {
        when(smsRepository.findByPhoneAndUsedFalseOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(Collections.emptyList());

        assertFalse(smsService.previewCode("13800138000", "654321"));
    }

    @Test
    void previewCode_shouldReturnFalseWhenExpired() {
        SmsVerificationCode record = new SmsVerificationCode();
        record.setPhone("13800138000");
        record.setCode("654321");
        record.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        record.setUsed(false);

        when(smsRepository.findByPhoneAndUsedFalseOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(List.of(record));

        assertFalse(smsService.previewCode("13800138000", "654321"));
        verify(smsRepository, never()).update(any());
    }

    @Test
    void previewCode_shouldReturnFalseWhenCodeMismatch() {
        SmsVerificationCode record = new SmsVerificationCode();
        record.setPhone("13800138000");
        record.setCode("654321");
        record.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        record.setUsed(false);

        when(smsRepository.findByPhoneAndUsedFalseOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(List.of(record));

        assertFalse(smsService.previewCode("13800138000", "111111"));
        verify(smsRepository, never()).update(any());
    }

    @Test
    void consumeCode_shouldMarkUsedWhenValidCode() {
        SmsVerificationCode record = new SmsVerificationCode();
        record.setPhone("13800138000");
        record.setCode("654321");
        record.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        record.setUsed(false);

        when(smsRepository.findByPhoneAndUsedFalseOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(List.of(record));

        assertTrue(smsService.consumeCode("13800138000", "654321"));
        assertTrue(record.isUsed());
        verify(smsRepository).update(record);
    }

    @Test
    void consumeCode_shouldReturnFalseWhenCodeMismatch() {
        SmsVerificationCode record = new SmsVerificationCode();
        record.setPhone("13800138000");
        record.setCode("654321");
        record.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        record.setUsed(false);

        when(smsRepository.findByPhoneAndUsedFalseOrderByCreatedTimeDesc("13800138000"))
            .thenReturn(List.of(record));

        assertFalse(smsService.consumeCode("13800138000", "111111"));
        verify(smsRepository, never()).update(any());
    }
}
