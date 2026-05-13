package com.xiaoyi.youzan.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.integration.staging.dto.RawSyncRequest;
import com.xiaoyi.integration.staging.dto.RawSyncResponse;
import com.xiaoyi.integration.staging.dto.YouzanExternalUseridSyncRequest;
import com.xiaoyi.integration.staging.dto.YouzanExternalUseridSyncResponse;
import com.xiaoyi.youzan.service.YouzanRawSyncService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

@Controller("/api/v1/raw-sync/youzan")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class YouzanRawSyncController {
    private final YouzanRawSyncService youzanRawSyncService;

    public YouzanRawSyncController(YouzanRawSyncService youzanRawSyncService) {
        this.youzanRawSyncService = youzanRawSyncService;
    }

    @Post("/customer")
    public HttpResponse<ApiResponse<RawSyncResponse>> syncCustomers(@Body RawSyncRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(youzanRawSyncService.syncCustomers(request == null ? null : request.configId())));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Post("/customer/external-userid")
    public HttpResponse<ApiResponse<YouzanExternalUseridSyncResponse>> syncExternalUserid(@Body YouzanExternalUseridSyncRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(youzanRawSyncService.syncExternalUserid(
                request == null ? null : request.configId(),
                request == null ? null : request.rawRecordIds())));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Post("/tag")
    public HttpResponse<ApiResponse<RawSyncResponse>> syncTags(@Body RawSyncRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(youzanRawSyncService.syncTags(request == null ? null : request.configId())));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Post("/order")
    public HttpResponse<ApiResponse<RawSyncResponse>> syncOrders(@Body RawSyncRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(youzanRawSyncService.syncOrders(request == null ? null : request.configId())));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, e.getMessage()));
        }
    }
}
