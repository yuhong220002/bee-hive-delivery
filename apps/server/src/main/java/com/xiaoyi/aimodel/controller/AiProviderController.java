package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiProviderCreateRequest;
import com.xiaoyi.aimodel.dto.AiProviderResponse;
import com.xiaoyi.aimodel.dto.AiProviderUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiProvider;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiProviderConflictException;
import com.xiaoyi.aimodel.exception.AiProviderNotFoundException;
import com.xiaoyi.aimodel.service.AiProviderService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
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
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.util.List;

@Controller("/api/v1/ai/providers")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiProviderController {
    private final AiProviderService providerService;

    public AiProviderController(AiProviderService providerService) {
        this.providerService = providerService;
    }

    @Post
    public HttpResponse<ApiResponse<AiProviderResponse>> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid AiProviderCreateRequest request
    ) {
        try {
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(toResponse(providerService.create(tenantId, request))));
        } catch (AiProviderConflictException ex) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Get
    public ApiResponse<List<AiProviderResponse>> list() {
        return ApiResponse.success(providerService.list().stream().map(this::toResponse).toList());
    }

    @Put("/{providerCode}")
    public HttpResponse<ApiResponse<AiProviderResponse>> update(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String providerCode,
        @Body @Valid AiProviderUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(providerService.update(tenantId, providerCode, request))));
        } catch (AiProviderNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Patch("/{providerCode}/status")
    public HttpResponse<ApiResponse<AiProviderResponse>> updateStatus(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String providerCode,
        @Body @Valid AiStatusUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(providerService.updateStatus(tenantId, providerCode, request.status()))));
        } catch (AiProviderNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    private AiProviderResponse toResponse(AiProvider provider) {
        return new AiProviderResponse(
            provider.getId(),
            provider.getTenantId(),
            provider.getProviderCode(),
            provider.getProviderType(),
            provider.getBaseUrl(),
            provider.getDocUrl(),
            provider.getTimeoutSeconds(),
            provider.getStatus(),
            provider.getDescription(),
            provider.getCreatedTime(),
            provider.getUpdatedTime()
        );
    }
}
