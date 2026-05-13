package com.xiaoyi.site.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.site.dto.*;
import com.xiaoyi.site.service.RegistrationInviteService;
import com.xiaoyi.site.service.RegistrationService;
import com.xiaoyi.site.service.SmsService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

import java.util.Map;

@Controller("/api/auth")
@Secured(SecurityRule.IS_ANONYMOUS)
@ExecuteOn(TaskExecutors.BLOCKING)
public class SiteAuthController {

    private final SmsService smsService;
    private final RegistrationInviteService registrationInviteService;
    private final RegistrationService registrationService;

    public SiteAuthController(SmsService smsService,
                              RegistrationInviteService registrationInviteService,
                              RegistrationService registrationService) {
        this.smsService = smsService;
        this.registrationInviteService = registrationInviteService;
        this.registrationService = registrationService;
    }

    @Post("/sms/send")
    public HttpResponse<ApiResponse<Void>> smsSend(HttpRequest<?> httpRequest, @Body SmsSendRequest request) {
        if (request.phone() == null || !request.phone().matches("^1\\d{10}$")) {
            return HttpResponse.badRequest(ApiResponse.error(400, "手机号格式不正确"));
        }
        try {
            smsService.sendCode(request.phone(), resolveSourceId(httpRequest));
        } catch (IllegalStateException e) {
            return HttpResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(ApiResponse.error(429, e.getMessage()));
        }
        return HttpResponse.ok(ApiResponse.success("验证码已发送", null));
    }

    @Post("/sms/verify")
    public HttpResponse<ApiResponse<Void>> smsVerify(@Body SmsVerifyRequest request) {
        if (request.phone() == null || request.code() == null) {
            return HttpResponse.badRequest(ApiResponse.error(400, "参数不完整"));
        }
        boolean valid = smsService.previewCode(request.phone(), request.code());
        if (valid) {
            return HttpResponse.ok(ApiResponse.success("验证成功", null));
        }
        return HttpResponse.badRequest(ApiResponse.error(400, "验证码不正确"));
    }

    @Post("/invite/verify")
    public HttpResponse<ApiResponse<Void>> inviteVerify(@Body InviteVerifyRequest request) {
        if (request.inviteCode() == null || request.inviteCode().isBlank()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "邀请码不能为空"));
        }
        boolean valid = registrationInviteService.verify(request.inviteCode());
        if (valid) {
            return HttpResponse.ok(ApiResponse.success("邀请码有效", null));
        }
        return HttpResponse.badRequest(ApiResponse.error(400, "邀请码无效"));
    }

    @Post("/register")
    public HttpResponse<ApiResponse<Map<String, Object>>> register(@Body RegisterRequest request) {
        try {
            Map<String, Object> data = registrationService.register(
                request.companyName(), request.name(), request.phone(),
                request.smsCode(), request.password(), request.inviteCode()
            );
            return HttpResponse.ok(ApiResponse.success("注册成功", data));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    private String resolveSourceId(HttpRequest<?> request) {
        String xForwardedFor = request.getHeaders().get("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            String[] parts = xForwardedFor.split(",");
            if (parts.length > 0) {
                return parts[0].trim();
            }
        }
        String xRealIp = request.getHeaders().get("X-Real-IP");
        if (xRealIp != null && !xRealIp.isBlank()) {
            return xRealIp.trim();
        }
        if (request.getRemoteAddress() != null && request.getRemoteAddress().getAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        return "unknown";
    }
}
