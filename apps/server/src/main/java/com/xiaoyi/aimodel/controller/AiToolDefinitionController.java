package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.dto.AiToolDefinitionCreateRequest;
import com.xiaoyi.aimodel.dto.AiToolDefinitionResponse;
import com.xiaoyi.aimodel.entity.AiToolDefinition;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiToolDefinitionConflictException;
import com.xiaoyi.aimodel.exception.AiToolDefinitionNotFoundException;
import com.xiaoyi.aimodel.service.AiToolDefinitionService;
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
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.util.List;

@Controller("/api/v1/ai/tools")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiToolDefinitionController {
    private final AiToolDefinitionService toolDefinitionService;

    public AiToolDefinitionController(AiToolDefinitionService toolDefinitionService) {
        this.toolDefinitionService = toolDefinitionService;
    }

    @Post
    public HttpResponse<ApiResponse<AiToolDefinitionResponse>> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid AiToolDefinitionCreateRequest request
    ) {
        try {
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(toResponse(toolDefinitionService.create(tenantId, request))));
        } catch (AiToolDefinitionConflictException ex) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Get
    public ApiResponse<List<AiToolDefinitionResponse>> list() {
        return ApiResponse.success(toolDefinitionService.list().stream().map(this::toResponse).toList());
    }

    @Patch("/{toolCode}/status")
    public HttpResponse<ApiResponse<AiToolDefinitionResponse>> updateStatus(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String toolCode,
        @Body @Valid AiStatusUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(toolDefinitionService.updateStatus(tenantId, toolCode, request.status()))));
        } catch (AiToolDefinitionNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    private AiToolDefinitionResponse toResponse(AiToolDefinition tool) {
        return new AiToolDefinitionResponse(
            tool.getId(),
            tool.getTenantId(),
            tool.getToolCode(),
            tool.getToolName(),
            tool.getRiskLevel(),
            tool.getSideEffect(),
            tool.getInputSchema(),
            tool.getStatus(),
            tool.getDescription(),
            tool.getCreatedTime(),
            tool.getUpdatedTime()
        );
    }
}
