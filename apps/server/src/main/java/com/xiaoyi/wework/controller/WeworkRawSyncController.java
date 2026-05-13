package com.xiaoyi.wework.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.integration.staging.dto.RawSyncRequest;
import com.xiaoyi.integration.staging.dto.RawSyncResponse;
import com.xiaoyi.wework.service.WeworkRawSyncService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

@Controller("/api/v1/raw-sync/wework")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class WeworkRawSyncController {
    private final WeworkRawSyncService weworkRawSyncService;

    public WeworkRawSyncController(WeworkRawSyncService weworkRawSyncService) {
        this.weworkRawSyncService = weworkRawSyncService;
    }

    @Post("/contact")
    public HttpResponse<ApiResponse<RawSyncResponse>> syncContacts(@Body RawSyncRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(weworkRawSyncService.syncContacts(request == null ? null : request.configId())));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Post("/tag")
    public HttpResponse<ApiResponse<RawSyncResponse>> syncTags(@Body RawSyncRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(weworkRawSyncService.syncTags(request == null ? null : request.configId())));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, e.getMessage()));
        }
    }
}
