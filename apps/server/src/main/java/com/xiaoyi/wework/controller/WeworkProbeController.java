package com.xiaoyi.wework.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.wework.dto.WeworkProbeResultResponse;
import com.xiaoyi.wework.service.WeworkProbeService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import lombok.RequiredArgsConstructor;

@Controller("/api/v1/wework/probe")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class WeworkProbeController {
    private final WeworkProbeService weworkProbeService;

    @Get("/token")
    public HttpResponse<ApiResponse<WeworkProbeResultResponse>> probeToken(
        @Header(TenantConstants.TENANT_HEADER) String tenantId
    ) {
        return HttpResponse.ok(ApiResponse.success(weworkProbeService.probeAccessToken(tenantId)));
    }

    @Get("/tag-groups")
    public HttpResponse<ApiResponse<WeworkProbeResultResponse>> probeTagGroups(
        @Header(TenantConstants.TENANT_HEADER) String tenantId
    ) {
        return HttpResponse.ok(ApiResponse.success(weworkProbeService.probeTagGroups(tenantId)));
    }

    @Get("/groups")
    public HttpResponse<ApiResponse<WeworkProbeResultResponse>> probeGroups(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "limit", defaultValue = "100") Integer limit,
        @QueryValue(value = "offset", defaultValue = "0") Integer offset
    ) {
        return HttpResponse.ok(ApiResponse.success(weworkProbeService.probeGroupList(tenantId, limit, offset)));
    }

    @Get("/groups/{chatId}")
    public HttpResponse<ApiResponse<WeworkProbeResultResponse>> probeGroupDetail(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String chatId,
        @QueryValue(value = "needName", defaultValue = "1") Integer needName
    ) {
        return HttpResponse.ok(ApiResponse.success(weworkProbeService.probeGroupDetail(tenantId, chatId, needName)));
    }

    @Get("/external-contacts")
    public HttpResponse<ApiResponse<WeworkProbeResultResponse>> probeExternalContacts(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue String userId
    ) {
        return HttpResponse.ok(ApiResponse.success(weworkProbeService.probeExternalContactList(tenantId, userId)));
    }

    @Get("/external-contacts/{externalUserId}")
    public HttpResponse<ApiResponse<WeworkProbeResultResponse>> probeExternalContactDetail(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String externalUserId
    ) {
        return HttpResponse.ok(ApiResponse.success(weworkProbeService.probeExternalContactDetail(tenantId, externalUserId)));
    }

    @Get("/external-contact-chain")
    public HttpResponse<ApiResponse<WeworkProbeResultResponse>> probeExternalContactChain(
        @Header(TenantConstants.TENANT_HEADER) String tenantId
    ) {
        return HttpResponse.ok(ApiResponse.success(weworkProbeService.probeExternalContactChain(tenantId)));
    }
}
