package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.XiaofeiChatRequest;
import com.xiaoyi.aimodel.dto.XiaofeiChatResponse;
import com.xiaoyi.aimodel.service.XiaofeiChatService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

@Controller("/api/v1/xiaofei")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class XiaofeiChatController {
    private final XiaofeiChatService xiaofeiChatService;

    public XiaofeiChatController(XiaofeiChatService xiaofeiChatService) {
        this.xiaofeiChatService = xiaofeiChatService;
    }

    @Post("/chat")
    public HttpResponse<?> chat(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid XiaofeiChatRequest request
    ) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            return HttpResponse.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(HttpStatus.FORBIDDEN.getCode(), "X-Tenant-Id must be system"));
        }

        try {
            XiaofeiChatResponse response = xiaofeiChatService.chat(request);
            return HttpResponse.ok(ApiResponse.success(response));
        } catch (IllegalArgumentException ex) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(HttpStatus.BAD_REQUEST.getCode(), ex.getMessage()));
        } catch (IllegalStateException ex) {
            return HttpResponse.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR.getCode(), ex.getMessage()));
        }
    }
}
