package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiInvokeRequest;
import com.xiaoyi.aimodel.dto.AiInvokeResponse;
import com.xiaoyi.aimodel.exception.AiInvokeException;
import com.xiaoyi.aimodel.service.AiInvokeService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

@Controller("/api/v1/ai/invoke")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiInvokeController {
    private final AiInvokeService invokeService;

    public AiInvokeController(AiInvokeService invokeService) {
        this.invokeService = invokeService;
    }

    @Post
    public HttpResponse<?> invoke(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid AiInvokeRequest request
    ) {
        try {
            AiInvokeResponse response = invokeService.invoke(tenantId, request);
            return HttpResponse.ok(ApiResponse.success(response));
        } catch (AiInvokeException ex) {
            return HttpResponse.status(ex.getHttpStatus())
                .body(ApiResponse.error(ex.getHttpStatus().getCode(), ex.getMessage()));
        }
    }
}
