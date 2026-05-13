package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiPersonaCreateRequest;
import com.xiaoyi.aimodel.dto.AiPersonaResponse;
import com.xiaoyi.aimodel.dto.AiPersonaUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiPersona;
import com.xiaoyi.aimodel.enums.AiConfigCategory;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.exception.AiPersonaConflictException;
import com.xiaoyi.aimodel.exception.AiPersonaNotFoundException;
import com.xiaoyi.aimodel.service.AiPersonaService;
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

@Controller("/api/v1/ai/personas")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiPersonaController {
    private final AiPersonaService personaService;

    public AiPersonaController(AiPersonaService personaService) {
        this.personaService = personaService;
    }

    @Post
    public HttpResponse<ApiResponse<AiPersonaResponse>> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid AiPersonaCreateRequest request
    ) {
        try {
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(toResponse(personaService.create(tenantId, request))));
        } catch (AiPersonaConflictException ex) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Get
    public HttpResponse<ApiResponse<List<AiPersonaResponse>>> list(
        @QueryValue Optional<AiConfigCategory> category,
        HttpRequest<?> request
    ) {
        if (request.getParameters().get("category") != null && category.isEmpty()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "Invalid category: " + request.getParameters().get("category")));
        }
        return HttpResponse.ok(ApiResponse.success(personaService.list(category.orElse(null)).stream().map(this::toResponse).toList()));
    }

    @Get("/{personaId}")
    public HttpResponse<ApiResponse<AiPersonaResponse>> getById(@PathVariable String personaId) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(personaService.getById(personaId))));
        } catch (AiPersonaNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        }
    }

    @Put("/{personaId}")
    public HttpResponse<ApiResponse<AiPersonaResponse>> update(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String personaId,
        @Body @Valid AiPersonaUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(personaService.update(tenantId, personaId, request))));
        } catch (AiPersonaNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    @Patch("/{personaId}/status")
    public HttpResponse<ApiResponse<AiPersonaResponse>> updateStatus(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String personaId,
        @Body @Valid AiStatusUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(personaService.updateStatus(tenantId, personaId, request.status()))));
        } catch (AiPersonaNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        }
    }

    private AiPersonaResponse toResponse(AiPersona persona) {
        return new AiPersonaResponse(
            persona.getId(),
            persona.getTenantId(),
            persona.getPersonaCode(),
            persona.getPersonaName(),
            persona.getSystemPrompt(),
            persona.getTemperature(),
            persona.getMaxTokens(),
            persona.getMaxHistoryMessages(),
            persona.getCategory(),
            persona.getStatus(),
            persona.getDescription(),
            persona.getCreatedTime(),
            persona.getUpdatedTime()
        );
    }
}
