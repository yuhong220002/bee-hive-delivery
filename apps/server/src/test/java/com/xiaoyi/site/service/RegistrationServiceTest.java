package com.xiaoyi.site.service;

import com.xiaoyi.auth.service.JwtService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.entity.TenantSourceBinding;
import com.xiaoyi.site.enums.InviteSourceType;
import com.xiaoyi.site.enums.RegistrationInviteStatus;
import com.xiaoyi.site.repository.GlobalUserRepository;
import com.xiaoyi.tenant.entity.Tenant;
import com.xiaoyi.tenant.repository.TenantRepository;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.repository.UserRepository;
import com.xiaoyi.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationServiceTest {

    @Mock private SmsService smsService;
    @Mock private RegistrationInviteService registrationInviteService;
    @Mock private TenantSourceBindingService tenantSourceBindingService;
    @Mock private TenantRepository tenantRepository;
    @Mock private UserRepository userRepository;
    @Mock private GlobalUserRepository globalUserRepository;
    @Mock private TenantContextAccessor tenantContextAccessor;
    @Mock private JwtService jwtService;
    @Mock private UserService userService;

    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            Supplier<Object> supplier = invocation.getArgument(1);
            return supplier.get();
        });

        registrationService = new RegistrationService(
            smsService,
            registrationInviteService,
            tenantSourceBindingService,
            tenantRepository,
            userRepository,
            globalUserRepository,
            tenantContextAccessor,
            jwtService,
            userService
        );
    }

    @Test
    void register_shouldSucceedAndKeepRequiredOrder() {
        RegistrationInvite invite = buildInvite("ri-001", RegistrationInviteStatus.ISSUED);

        when(smsService.previewCode("13800138000", "123456")).thenReturn(true);
        when(registrationInviteService.verify("ABC123")).thenReturn(true);
        when(registrationInviteService.findByInviteCode("ABC123")).thenReturn(Optional.of(invite));
        when(tenantSourceBindingService.findByRegistrationInviteId("ri-001")).thenReturn(Optional.empty());
        when(globalUserRepository.existsByPhone("13800138000")).thenReturn(false);
        when(tenantRepository.save(any(Tenant.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User user = i.getArgument(0);
            user.setId("user-001");
            user.setTenantId("tenant-001");
            return user;
        });
        when(registrationInviteService.claimAsUsed("ri-001")).thenReturn(true);
        when(tenantSourceBindingService.createBinding(anyString(), anyString())).thenReturn(new TenantSourceBinding());
        when(smsService.consumeCode("13800138000", "123456")).thenReturn(true);
        when(jwtService.generateToken(any(User.class), any())).thenReturn(
            new JwtService.TokenGenerationResult("jwt-token-xxx", "jti-xxx")
        );

        Map<String, Object> result = registrationService.register(
            "企业A", "张三", "13800138000", "123456", "pass123", "ABC123"
        );

        assertNotNull(result);
        assertEquals("jwt-token-xxx", result.get("token"));

        InOrder inOrder = inOrder(
            smsService,
            registrationInviteService,
            tenantSourceBindingService,
            globalUserRepository,
            tenantRepository,
            userRepository,
            jwtService
        );
        inOrder.verify(smsService).previewCode("13800138000", "123456");
        inOrder.verify(registrationInviteService).verify("ABC123");
        inOrder.verify(registrationInviteService).findByInviteCode("ABC123");
        inOrder.verify(tenantSourceBindingService).findByRegistrationInviteId("ri-001");
        inOrder.verify(globalUserRepository).existsByPhone("13800138000");
        inOrder.verify(tenantRepository).save(any(Tenant.class));
        inOrder.verify(userRepository).save(any(User.class));
        inOrder.verify(registrationInviteService).claimAsUsed("ri-001");
        inOrder.verify(tenantSourceBindingService).createBinding(anyString(), anyString());
        inOrder.verify(smsService).consumeCode("13800138000", "123456");
        inOrder.verify(jwtService).generateToken(any(User.class), any());
    }

    @Test
    void register_shouldFallbackCompanyNameAndNicknameFromPhoneWhenPageDoesNotProvideThem() {
        RegistrationInvite invite = buildInvite("ri-001", RegistrationInviteStatus.ISSUED);

        when(smsService.previewCode("13800138000", "123456")).thenReturn(true);
        when(registrationInviteService.verify("ABC123")).thenReturn(true);
        when(registrationInviteService.findByInviteCode("ABC123")).thenReturn(Optional.of(invite));
        when(tenantSourceBindingService.findByRegistrationInviteId("ri-001")).thenReturn(Optional.empty());
        when(globalUserRepository.existsByPhone("13800138000")).thenReturn(false);
        when(tenantRepository.save(any(Tenant.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User user = i.getArgument(0);
            user.setId("user-001");
            user.setTenantId("tenant-001");
            return user;
        });
        when(registrationInviteService.claimAsUsed("ri-001")).thenReturn(true);
        when(tenantSourceBindingService.createBinding(anyString(), anyString())).thenReturn(new TenantSourceBinding());
        when(smsService.consumeCode("13800138000", "123456")).thenReturn(true);
        when(jwtService.generateToken(any(User.class), any())).thenReturn(
            new JwtService.TokenGenerationResult("jwt-token-xxx", "jti-xxx")
        );

        registrationService.register(null, null, "13800138000", "123456", "pass123", "ABC123");

        verify(tenantRepository).save(argThat(tenant -> "试用租户-8000".equals(tenant.getName())));
        verify(userRepository).save(argThat(user -> "用户8000".equals(user.getNickname())));
    }

    @Test
    void register_shouldRejectWhenSourceAlreadyBound() {
        RegistrationInvite invite = buildInvite("ri-001", RegistrationInviteStatus.ISSUED);
        when(smsService.previewCode("13800138000", "123456")).thenReturn(true);
        when(registrationInviteService.verify("ABC123")).thenReturn(true);
        when(registrationInviteService.findByInviteCode("ABC123")).thenReturn(Optional.of(invite));
        when(tenantSourceBindingService.findByRegistrationInviteId("ri-001")).thenReturn(Optional.of(new TenantSourceBinding()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            registrationService.register("企业A", "张三", "13800138000", "123456", "pass123", "ABC123")
        );

        assertEquals("该来源已完成注册", ex.getMessage());
        verify(globalUserRepository, never()).existsByPhone(anyString());
    }

    @Test
    void register_shouldFailWhenInviteAlreadyUsed() {
        when(smsService.previewCode("13800138000", "123456")).thenReturn(true);
        when(registrationInviteService.verify("ABC123")).thenReturn(false);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            registrationService.register("企业A", "张三", "13800138000", "123456", "pass123", "ABC123")
        );

        assertEquals("邀请码无效", ex.getMessage());
    }

    @Test
    void register_shouldFailWhenInviteRecordMissing() {
        when(smsService.previewCode("13800138000", "123456")).thenReturn(true);
        when(registrationInviteService.verify("ABC123")).thenReturn(true);
        when(registrationInviteService.findByInviteCode("ABC123")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            registrationService.register("企业A", "张三", "13800138000", "123456", "pass123", "ABC123")
        );

        assertEquals("邀请码无效", ex.getMessage());
    }

    @Test
    void register_shouldFailWhenConsumeCodeFailedAfterClaim() {
        RegistrationInvite invite = buildInvite("ri-001", RegistrationInviteStatus.ISSUED);

        when(smsService.previewCode("13800138000", "123456")).thenReturn(true);
        when(registrationInviteService.verify("ABC123")).thenReturn(true);
        when(registrationInviteService.findByInviteCode("ABC123")).thenReturn(Optional.of(invite));
        when(tenantSourceBindingService.findByRegistrationInviteId("ri-001")).thenReturn(Optional.empty());
        when(globalUserRepository.existsByPhone("13800138000")).thenReturn(false);
        when(tenantRepository.save(any(Tenant.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User user = i.getArgument(0);
            user.setId("user-001");
            user.setTenantId("tenant-001");
            return user;
        });
        when(registrationInviteService.claimAsUsed("ri-001")).thenReturn(true);
        when(tenantSourceBindingService.createBinding(anyString(), anyString())).thenReturn(new TenantSourceBinding());
        when(smsService.consumeCode("13800138000", "123456")).thenReturn(false);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            registrationService.register("企业A", "张三", "13800138000", "123456", "pass123", "ABC123")
        );

        assertEquals("验证码不正确", ex.getMessage());
        verify(registrationInviteService).claimAsUsed("ri-001");
        verify(tenantSourceBindingService).createBinding(anyString(), anyString());
        verify(jwtService, never()).generateToken(any(User.class), any());
    }

    private RegistrationInvite buildInvite(String id, RegistrationInviteStatus status) {
        RegistrationInvite invite = new RegistrationInvite();
        invite.setId(id);
        invite.setInviteCode("ABC123");
        invite.setStatus(status);
        invite.setSourceType(InviteSourceType.JUZI);
        invite.setSourceConfigId("bot-1");
        invite.setSourceUserId("ext-user-1");
        return invite;
    }
}
