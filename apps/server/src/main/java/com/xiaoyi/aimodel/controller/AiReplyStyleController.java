package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiReplyStyleCreateRequest;
import com.xiaoyi.aimodel.dto.AiReplyStyleResponse;
import com.xiaoyi.aimodel.dto.AiReplyStyleUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiReplyStyle;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.exception.AiReplyStyleConflictException;
import com.xiaoyi.aimodel.exception.AiReplyStyleNotFoundException;
import com.xiaoyi.aimodel.exception.AiReplyStylePermissionDeniedException;
import com.xiaoyi.aimodel.service.AiReplyStyleService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Patch;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Optional;

@Controller("/api/v1/ai/reply-styles")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiReplyStyleController {
    private final AiReplyStyleService replyStyleService;

    public AiReplyStyleController(AiReplyStyleService replyStyleService) {
        this.replyStyleService = replyStyleService;
    }

    @Post
    public HttpResponse<ApiResponse<AiReplyStyleResponse>> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid AiReplyStyleCreateRequest request
    ) {
        try {
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(toResponse(replyStyleService.create(tenantId, request))));
        } catch (AiReplyStyleConflictException ex) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, ex.getMessage()));
        } catch (AiReplyStylePermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Get
    public HttpResponse<ApiResponse<List<AiReplyStyleResponse>>> list(
        @QueryValue Optional<AiConfigCategory> category,
        HttpRequest<?> request
    ) {
        if (request.getParameters().get("category") != null && category.isEmpty()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "Invalid category: " + request.getParameters().get("category")));
        }
        return HttpResponse.ok(ApiResponse.success(replyStyleService.list(category.orElse(null)).stream().map(this::toResponse).toList()));
    }

    @Get("/{replyStyleId}")
    public HttpResponse<ApiResponse<AiReplyStyleResponse>> getById(@PathVariable String replyStyleId) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(replyStyleService.getById(replyStyleId))));
        } catch (AiReplyStyleNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        }
    }

    @Put("/{replyStyleId}")
    public HttpResponse<ApiResponse<AiReplyStyleResponse>> update(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String replyStyleId,
        @Body @Valid AiReplyStyleUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(replyStyleService.update(tenantId, replyStyleId, request))));
        } catch (AiReplyStyleNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiReplyStylePermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, ex.getMessage()));
        }
    }

    @Patch("/{replyStyleId}/status")
    public HttpResponse<ApiResponse<AiReplyStyleResponse>> updateStatus(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String replyStyleId,
        @Body @Valid AiStatusUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(replyStyleService.updateStatus(tenantId, replyStyleId, request.status()))));
        } catch (AiReplyStyleNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiReplyStylePermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    private AiReplyStyleResponse toResponse(AiReplyStyle replyStyle) {
        return new AiReplyStyleResponse(
            replyStyle.getId(),
            replyStyle.getTenantId(),
            replyStyle.getStyleCode(),
            replyStyle.getStyleName(),
            replyStyle.getStylePrompt(),
            replyStyle.getCategory(),
            replyStyle.getStatus(),
            replyStyle.getDescription(),
            replyStyle.getCreatedTime(),
            replyStyle.getUpdatedTime()
        );
    }
}
