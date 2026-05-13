package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiModelCreateRequest;
import com.xiaoyi.aimodel.dto.AiModelResponse;
import com.xiaoyi.aimodel.dto.AiModelUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiModel;
import com.xiaoyi.aimodel.exception.AiModelConflictException;
import com.xiaoyi.aimodel.exception.AiModelNotFoundException;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiProviderNotFoundException;
import com.xiaoyi.aimodel.service.AiModelService;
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

@Controller("/api/v1/ai/models")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiModelController {
    private final AiModelService modelService;

    public AiModelController(AiModelService modelService) {
        this.modelService = modelService;
    }

    @Post
    public HttpResponse<ApiResponse<AiModelResponse>> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid AiModelCreateRequest request
    ) {
        try {
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(toResponse(modelService.create(tenantId, request))));
        } catch (AiProviderNotFoundException | AiModelNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiModelConflictException ex) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Get
    public ApiResponse<List<AiModelResponse>> list() {
        return ApiResponse.success(modelService.list().stream().map(this::toResponse).toList());
    }

    @Put("/{providerCode}/{modelCode}")
    public HttpResponse<ApiResponse<AiModelResponse>> update(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String providerCode,
        @PathVariable String modelCode,
        @Body @Valid AiModelUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(modelService.update(tenantId, providerCode, modelCode, request))));
        } catch (AiModelNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Patch("/{providerCode}/{modelCode}/status")
    public HttpResponse<ApiResponse<AiModelResponse>> updateStatus(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String providerCode,
        @PathVariable String modelCode,
        @Body @Valid AiStatusUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(modelService.updateStatus(tenantId, providerCode, modelCode, request.status()))));
        } catch (AiModelNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    private AiModelResponse toResponse(AiModel model) {
        return new AiModelResponse(
            model.getId(),
            model.getTenantId(),
            model.getModelCode(),
            model.getProviderCode(),
            model.getModelName(),
            model.getCapability(),
            model.getContextWindow(),
            model.getOutputLimit(),
            model.getReasoning(),
            model.getToolCall(),
            model.getCostInput(),
            model.getCostOutput(),
            model.getTemperatureDefault(),
            model.getStatus(),
            model.getCreatedTime(),
            model.getUpdatedTime()
        );
    }
}
