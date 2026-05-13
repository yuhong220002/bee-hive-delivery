package com.xiaoyi.site.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.site.dto.*;
import com.xiaoyi.site.service.RegistrationInviteService;
import com.xiaoyi.site.service.RegistrationService;
import com.xiaoyi.site.service.SmsService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SiteAuthControllerTest {

    @Mock private SmsService smsService;
    @Mock private RegistrationInviteService registrationInviteService;
    @Mock private RegistrationService registrationService;

    private SiteAuthController controller;
    private HttpRequest<?> httpRequest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new SiteAuthController(smsService, registrationInviteService, registrationService);
        httpRequest = HttpRequest.POST("/api/auth/sms/send", "{}");
    }

    // --- smsSend ---

    @Test
    void smsSend_shouldReturn400WhenPhoneInvalid() {
        HttpResponse<ApiResponse<Void>> resp = controller.smsSend(httpRequest, new SmsSendRequest("123"));
        assertEquals(HttpStatus.BAD_REQUEST, resp.status());
        assertEquals(400, resp.body().getCode());
    }

    @Test
    void smsSend_shouldReturn200WhenPhoneValid() {
        HttpResponse<ApiResponse<Void>> resp = controller.smsSend(httpRequest, new SmsSendRequest("13800138000"));
        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
        verify(smsService).sendCode(eq("13800138000"), anyString());
    }

    @Test
    void smsSend_shouldReturn429WhenRateLimited() {
        doThrow(new IllegalStateException("发送过于频繁，请稍后再试"))
            .when(smsService)
            .sendCode(eq("13800138000"), anyString());

        HttpResponse<ApiResponse<Void>> resp = controller.smsSend(httpRequest, new SmsSendRequest("13800138000"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, resp.status());
        assertEquals(429, resp.body().getCode());
        assertEquals("发送过于频繁，请稍后再试", resp.body().getMessage());
    }

    @Test
    void smsSend_shouldReturn429WhenDailyLimitExceeded() {
        doThrow(new IllegalStateException("今日发送次数已达上限"))
            .when(smsService)
            .sendCode(eq("13800138000"), anyString());

        HttpResponse<ApiResponse<Void>> resp = controller.smsSend(httpRequest, new SmsSendRequest("13800138000"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, resp.status());
        assertEquals("今日发送次数已达上限", resp.body().getMessage());
    }

    // --- smsVerify ---

    @Test
    void smsVerify_shouldReturn400WhenParamsNull() {
        HttpResponse<ApiResponse<Void>> resp = controller.smsVerify(new SmsVerifyRequest(null, "123456"));
        assertEquals(HttpStatus.BAD_REQUEST, resp.status());
    }

    @Test
    void smsVerify_shouldReturn200WhenValid() {
        when(smsService.previewCode("13800138000", "123456")).thenReturn(true);

        HttpResponse<ApiResponse<Void>> resp = controller.smsVerify(new SmsVerifyRequest("13800138000", "123456"));
        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
    }

    @Test
    void smsVerify_shouldReturn400WhenInvalid() {
        when(smsService.previewCode("13800138000", "654321")).thenReturn(false);

        HttpResponse<ApiResponse<Void>> resp = controller.smsVerify(new SmsVerifyRequest("13800138000", "654321"));
        assertEquals(HttpStatus.BAD_REQUEST, resp.status());
        assertEquals(400, resp.body().getCode());
    }

    // --- inviteVerify ---

    @Test
    void inviteVerify_shouldReturn400WhenCodeBlank() {
        HttpResponse<ApiResponse<Void>> resp = controller.inviteVerify(new InviteVerifyRequest(""));
        assertEquals(HttpStatus.BAD_REQUEST, resp.status());
    }

    @Test
    void inviteVerify_shouldReturn200WhenValid() {
        when(registrationInviteService.verify("ABC123")).thenReturn(true);

        HttpResponse<ApiResponse<Void>> resp = controller.inviteVerify(new InviteVerifyRequest("ABC123"));
        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
    }

    @Test
    void inviteVerify_shouldReturn400WhenInvalid() {
        when(registrationInviteService.verify("INVALID")).thenReturn(false);

        HttpResponse<ApiResponse<Void>> resp = controller.inviteVerify(new InviteVerifyRequest("INVALID"));
        assertEquals(HttpStatus.BAD_REQUEST, resp.status());
        assertEquals(400, resp.body().getCode());
    }

    // --- register ---

    @Test
    void register_shouldReturn200OnSuccess() {
        Map<String, Object> mockData = Map.of("token", "jwt-xxx", "user", Map.of("id", "u1"));
        when(registrationService.register("企业A", "张三", "13800138000", "123456", "pass123", "ABC123"))
            .thenReturn(mockData);

        HttpResponse<ApiResponse<Map<String, Object>>> resp = controller.register(
            new RegisterRequest("企业A", "张三", "13800138000", "123456", "pass123", "ABC123")
        );

        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
        assertEquals("jwt-xxx", resp.body().getData().get("token"));
    }

    @Test
    void register_shouldReturn400WhenValidationFails() {
        when(registrationService.register("企业A", "张三", "13800138000", "123456", "pass123", "INVALID"))
            .thenThrow(new IllegalArgumentException("邀请码无效"));

        HttpResponse<ApiResponse<Map<String, Object>>> resp = controller.register(
            new RegisterRequest("企业A", "张三", "13800138000", "123456", "pass123", "INVALID")
        );

        assertEquals(HttpStatus.BAD_REQUEST, resp.status());
        assertEquals(400, resp.body().getCode());
        assertEquals("邀请码无效", resp.body().getMessage());
    }

    @Test
    void register_shouldAcceptPagePayloadWithoutCompanyNameAndName() {
        Map<String, Object> mockData = Map.of("token", "jwt-xxx", "user", Map.of("id", "u1"));
        when(registrationService.register(null, null, "13800138000", "123456", "pass123", "ABC123"))
            .thenReturn(mockData);

        HttpResponse<ApiResponse<Map<String, Object>>> resp = controller.register(
            new RegisterRequest(null, null, "13800138000", "123456", "pass123", "ABC123")
        );

        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
        assertEquals("jwt-xxx", resp.body().getData().get("token"));
    }
}
