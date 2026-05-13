package com.xiaoyi.site.service;

import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.auth.service.JwtService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.repository.GlobalUserRepository;
import com.xiaoyi.tenant.entity.Tenant;
import com.xiaoyi.tenant.enums.TenantStatus;
import com.xiaoyi.tenant.repository.TenantRepository;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.service.UserService;
import com.xiaoyi.user.repository.UserRepository;
import io.micronaut.data.exceptions.DataAccessException;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mindrot.jbcrypt.BCrypt;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class RegistrationService {

    private final SmsService smsService;
    private final RegistrationInviteService registrationInviteService;
    private final TenantSourceBindingService tenantSourceBindingService;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final GlobalUserRepository globalUserRepository;
    private final TenantContextAccessor tenantContextAccessor;
    private final JwtService jwtService;
    private final UserService userService;

    @Transactional
    public Map<String, Object> register(String companyName, String name, String phone,
                                         String smsCode, String password, String inviteCode) {

        // 1. Validate inputs
        if (phone == null || !phone.matches("^1\\d{10}$")) throw new IllegalArgumentException("手机号格式不正确");
        if (password == null || password.length() < 6) throw new IllegalArgumentException("密码至少6位");
        if (smsCode == null || smsCode.isBlank()) throw new IllegalArgumentException("请先获取验证码");
        if (inviteCode == null || inviteCode.isBlank()) throw new IllegalArgumentException("邀请码不能为空");

        String resolvedCompanyName = resolveCompanyName(companyName, phone);
        String resolvedName = resolveName(name, phone);

        if (!smsService.previewCode(phone, smsCode)) {
            throw new IllegalArgumentException("验证码不正确");
        }

        if (!registrationInviteService.verify(inviteCode)) {
            throw new IllegalArgumentException("邀请码无效");
        }

        RegistrationInvite registrationInvite = registrationInviteService.findByInviteCode(inviteCode)
            .orElseThrow(() -> new IllegalArgumentException("邀请码无效"));

        if (tenantSourceBindingService.findByRegistrationInviteId(registrationInvite.getId()).isPresent()) {
            throw new IllegalArgumentException("该来源已完成注册");
        }

        if (globalUserRepository.existsByPhone(phone)) {
            throw new IllegalArgumentException("该手机号已注册");
        }

        String newTenantId = UlidCreator.getUlid().toString();

        User createdUser;
        try {
            createdUser = tenantContextAccessor.withTenantId(newTenantId, () -> {
                Tenant tenant = new Tenant();
                tenant.setName(resolvedCompanyName);
                tenant.setStatus(TenantStatus.ACTIVE);
                tenantRepository.save(tenant);

                User user = new User();
                user.setUsername(phone);
                user.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()));
                user.setNickname(resolvedName);
                user.setPhone(phone);
                user.setRoleId("admin");
                user.setEnabled(true);
                user.setStatus("active");
                return userRepository.save(user);
            });
        } catch (DataAccessException e) {
            if (e.getMessage() != null && e.getMessage().contains("uniq_user_phone")) {
                throw new IllegalArgumentException("该手机号已注册");
            }
            throw e;
        }

        if (!registrationInviteService.claimAsUsed(registrationInvite.getId())) {
            throw new IllegalArgumentException("邀请码无效");
        }

        tenantSourceBindingService.createBinding(newTenantId, registrationInvite.getId());

        if (!smsService.consumeCode(phone, smsCode)) {
            throw new IllegalArgumentException("验证码不正确");
        }

        var tokenResult = jwtService.generateToken(createdUser, List.of("*"));
        userService.updateActiveTokenId(createdUser.getId(), createdUser.getTenantId(), tokenResult.jti());

        log.info(
            "[REGISTER] tenantId={} inviteCodeMasked={} sourceType={} sourceConfigId={} sourceUserId={}",
            newTenantId,
            RegistrationInviteService.maskInviteCode(registrationInvite.getInviteCode()),
            registrationInvite.getSourceType(),
            registrationInvite.getSourceConfigId(),
            registrationInvite.getSourceUserId()
        );

        // 8. Build response matching mock format
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", createdUser.getId());
        userInfo.put("username", createdUser.getUsername());
        userInfo.put("nickname", createdUser.getNickname());
        userInfo.put("role", createdUser.getRoleId());
        userInfo.put("roleId", createdUser.getRoleId());
        userInfo.put("permissions", List.of("*"));
        userInfo.put("tenantId", createdUser.getTenantId());

        Map<String, Object> data = new HashMap<>();
        data.put("token", tokenResult.token());
        data.put("user", userInfo);

        return data;
    }

    private String resolveCompanyName(String companyName, String phone) {
        if (companyName != null && !companyName.isBlank()) {
            return companyName.trim();
        }
        return "试用租户-" + phone.substring(phone.length() - 4);
    }

    private String resolveName(String name, String phone) {
        if (name != null && !name.isBlank()) {
            return name.trim();
        }
        return "用户" + phone.substring(phone.length() - 4);
    }
}
