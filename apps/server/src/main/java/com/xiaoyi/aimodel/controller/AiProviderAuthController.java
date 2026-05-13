package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiProviderAuthCreateRequest;
import com.xiaoyi.aimodel.dto.AiProviderAuthResponse;
import com.xiaoyi.aimodel.dto.AiProviderAuthUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiProviderAuth;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiProviderAuthConflictException;
import com.xiaoyi.aimodel.exception.AiProviderAuthNotFoundException;
import com.xiaoyi.aimodel.exception.AiProviderNotFoundException;
import com.xiaoyi.aimodel.service.AiProviderAuthService;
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

@Controller("/api/v1/ai/provider-auths")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiProviderAuthController {
    private final AiProviderAuthService providerAuthService;

    public AiProviderAuthController(AiProviderAuthService providerAuthService) {
        this.providerAuthService = providerAuthService;
    }

    @Post
    public HttpResponse<ApiResponse<AiProviderAuthResponse>> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid AiProviderAuthCreateRequest request
    ) {
        try {
            return HttpResponse.status(HttpStatus.CREATED)
                .body(ApiResponse.success(toResponse(providerAuthService.create(tenantId, request))));
        } catch (AiProviderNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiProviderAuthConflictException ex) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Get
    public ApiResponse<List<AiProviderAuthResponse>> list(@Header(TenantConstants.TENANT_HEADER) String tenantId) {
        return ApiResponse.success(providerAuthService.listMasked(tenantId));
    }

    @Put("/{id}")
    public HttpResponse<ApiResponse<AiProviderAuthResponse>> update(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String id,
        @Body @Valid AiProviderAuthUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(providerAuthService.update(tenantId, id, request))));
        } catch (AiProviderAuthNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Patch("/{id}/status")
    public HttpResponse<ApiResponse<AiProviderAuthResponse>> updateStatus(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String id,
        @Body @Valid AiStatusUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(providerAuthService.updateStatus(tenantId, id, request.status()))));
        } catch (AiProviderAuthNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    private AiProviderAuthResponse toResponse(AiProviderAuth auth) {
        return new AiProviderAuthResponse(
            auth.getId(),
            auth.getTenantId(),
            auth.getProviderCode(),
            auth.getAuthType(),
            maskAuthPayload(auth.getAuthPayload()),
            auth.getStatus(),
            auth.getDescription(),
            auth.getCreatedTime(),
            auth.getUpdatedTime()
        );
    }

    private String maskAuthPayload(String authPayload) {
        if (authPayload == null || authPayload.isBlank()) {
            return null;
        }
        if (authPayload.length() <= 4) {
            return "****";
        }
        return "****" + authPayload.substring(authPayload.length() - 4);
    }
}
