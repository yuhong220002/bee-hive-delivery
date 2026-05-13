package com.xiaoyi.juzi.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.dto.JuziWecomAccountCreateRequest;
import com.xiaoyi.juzi.dto.JuziWecomAccountExpireUpdateRequest;
import com.xiaoyi.juzi.dto.JuziWecomAccountListResponse;
import com.xiaoyi.juzi.dto.JuziWecomAccountResponse;
import com.xiaoyi.juzi.dto.JuziWecomAccountStatusUpdateRequest;
import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.exception.JuziWecomAccountBindingNotFoundException;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Controller("/api/admin/v1/juzi-wecom-accounts")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
@Slf4j
public class JuziWecomAccountController {
    private final JuziWecomAccountBindingService juziWecomAccountBindingService;
    private final TenantContextAccessor tenantContextAccessor;

    @Post
    public HttpResponse<ApiResponse<JuziWecomAccountResponse>> create(@Body JuziWecomAccountCreateRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        JuziWecomAccountBinding binding = juziWecomAccountBindingService.createOrUpdateBinding(
            tenantId,
            request == null ? null : request.tokenValue(),
            request == null ? null : request.imBotId(),
            request == null ? null : request.botWxId(),
            request == null ? null : request.wecomUserId(),
            request == null ? null : request.botNickName(),
            request == null ? null : request.remark(),
            request == null ? null : request.expiresAt()
        );
        return HttpResponse.ok(ApiResponse.success(JuziWecomAccountResponse.from(binding)));
    }

    @Get
    public HttpResponse<ApiResponse<JuziWecomAccountListResponse>> list() {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        List<JuziWecomAccountResponse> responses = juziWecomAccountBindingService.listByTenant(tenantId).stream()
            .map(JuziWecomAccountResponse::from)
            .toList();
        return HttpResponse.ok(ApiResponse.success(new JuziWecomAccountListResponse(responses, responses.size())));
    }

    @Put("/{id}/status")
    public HttpResponse<ApiResponse<JuziWecomAccountResponse>> updateStatus(@PathVariable String id, @Body JuziWecomAccountStatusUpdateRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        try {
            JuziWecomAccountBinding binding = juziWecomAccountBindingService.updateStatus(
                tenantId,
                id,
                request == null ? null : request.status()
            );
            return HttpResponse.ok(ApiResponse.success(JuziWecomAccountResponse.from(binding)));
        } catch (JuziWecomAccountBindingNotFoundException e) {
            log.warn("句子企微账号状态更新失败 tenantId={} bindingId={} 原因={}", tenantId, id, e.getMessage());
            return HttpResponse.ok(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Put("/{id}/expires-at")
    public HttpResponse<ApiResponse<JuziWecomAccountResponse>> updateExpiresAt(@PathVariable String id, @Body JuziWecomAccountExpireUpdateRequest request) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        try {
            JuziWecomAccountBinding binding = juziWecomAccountBindingService.updateExpiresAt(
                tenantId,
                id,
                request == null ? null : request.expiresAt()
            );
            return HttpResponse.ok(ApiResponse.success(JuziWecomAccountResponse.from(binding)));
        } catch (JuziWecomAccountBindingNotFoundException e) {
            log.warn("句子企微账号有效期更新失败 tenantId={} bindingId={} 原因={}", tenantId, id, e.getMessage());
            return HttpResponse.ok(ApiResponse.error(404, e.getMessage()));
        }
    }
}
