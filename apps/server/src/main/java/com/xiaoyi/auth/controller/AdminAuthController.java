package com.xiaoyi.auth.controller;

import com.xiaoyi.auth.dto.LoginRequest;
import com.xiaoyi.auth.service.JwtService;
import com.xiaoyi.auth.service.UserPermissionService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.service.UserService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import io.micronaut.security.utils.SecurityService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller("/api/admin/v1/auth")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AdminAuthController {
    private final UserService userService;
    private final JwtService jwtService;
    private final UserPermissionService permissionService;
    private final SecurityService securityService;

    public AdminAuthController(UserService userService, JwtService jwtService, UserPermissionService permissionService, SecurityService securityService) {
        this.userService = userService;
        this.jwtService = jwtService;
        this.permissionService = permissionService;
        this.securityService = securityService;
    }

    @Post("/login")
    @Secured(SecurityRule.IS_ANONYMOUS)
    public HttpResponse<ApiResponse<Map<String, Object>>> login(@Body LoginRequest request) {
        if (request == null || request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "用户名不能为空"));
        }
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "密码不能为空"));
        }

        Optional<User> userOpt = userService.findByUsername(request.getUsername().trim());
        if (userOpt.isEmpty()) {
            return HttpResponse.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(401, "用户名或密码错误"));
        }

        User user = userOpt.get();
        if (!userService.checkPassword(request.getPassword(), user.getPassword())) {
            return HttpResponse.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(401, "用户名或密码错误"));
        }

        if (!user.isEnabled()) {
            return HttpResponse.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(401, "用户账户已被禁用"));
        }

        List<String> permissions = permissionService.resolvePermissions(user);
        var tokenResult = jwtService.generateToken(user, permissions);
        userService.updateActiveTokenId(user.getId(), user.getTenantId(), tokenResult.jti());

        Map<String, Object> roleInfo = new HashMap<>();
        roleInfo.put("roleId", user.getRoleId());
        roleInfo.put("superAdmin", "super_admin".equals(user.getRoleId()));

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("nickname", user.getNickname());
        userInfo.put("role", user.getRoleId());
        userInfo.put("roleId", user.getRoleId());
        userInfo.put("permissions", permissions);
        userInfo.put("tenantId", user.getTenantId());

        Map<String, Object> responseData = Map.of(
            "token", tokenResult.token(),
            "user", userInfo
        );

        return HttpResponse.ok(ApiResponse.success("登录成功", responseData));
    }

    @Post("/logout")
    public HttpResponse<ApiResponse<Void>> logout() {
        securityService.getAuthentication().ifPresent(auth -> {
            String userId = auth.getName();
            String tenantId = (String) auth.getAttributes().get("tenantId");
            userService.updateActiveTokenId(userId, tenantId, null);
        });
        return HttpResponse.ok(ApiResponse.success("登出成功", null));
    }
}
