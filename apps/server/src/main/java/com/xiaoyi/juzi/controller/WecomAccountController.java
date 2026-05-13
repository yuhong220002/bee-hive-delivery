package com.xiaoyi.juzi.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.dto.WecomAccountListItemResponse;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Controller("/api/admin/v1/wecom")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class WecomAccountController {
    private final JuziWecomAccountBindingService juziWecomAccountBindingService;
    private final TenantContextAccessor tenantContextAccessor;

    @Get("/accounts")
    public HttpResponse<ApiResponse<List<WecomAccountListItemResponse>>> listAccounts() {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        List<WecomAccountListItemResponse> responses = juziWecomAccountBindingService.listDashboardAccounts(tenantId)
            .stream()
            .map(WecomAccountListItemResponse::from)
            .toList();
        return HttpResponse.ok(ApiResponse.success(responses));
    }
}
