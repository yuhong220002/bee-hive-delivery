package com.xiaoyi.platformconfig.controller;

import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.platformconfig.dto.PlatformConfigCreateRequest;
import com.xiaoyi.platformconfig.dto.PlatformConfigResponse;
import com.xiaoyi.platformconfig.dto.PlatformConfigUpdateRequest;
import com.xiaoyi.platformconfig.entity.PlatformConfig;
import com.xiaoyi.platformconfig.exception.PlatformConfigConflictException;
import com.xiaoyi.platformconfig.exception.PlatformConfigNotFoundException;
import com.xiaoyi.platformconfig.service.PlatformConfigService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.*;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import io.micronaut.validation.Validated;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

@Controller("/api/v1/platform-configs")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
@Validated
@RequiredArgsConstructor
public class PlatformConfigController {
    private final PlatformConfigService configService;

    @Post
    public HttpResponse<?> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid PlatformConfigCreateRequest request
    ) {
        try {
            PlatformConfig config = configService.create(tenantId, request);
            return HttpResponse.created(toResponse(config));
        } catch (PlatformConfigConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }

    @Get("/{moduleCode}/{configCode}")
    public HttpResponse<PlatformConfigResponse> get(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String moduleCode,
        @PathVariable String configCode
    ) {
        return configService.get(tenantId, moduleCode, configCode)
            .map(this::toResponse)
            .map(HttpResponse::ok)
            .orElse(HttpResponse.notFound());
    }

    @Get
    public List<PlatformConfigResponse> listByModule(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "moduleCode") String moduleCode
    ) {
        return configService.listByModule(tenantId, moduleCode).stream()
            .map(this::toResponse)
            .toList();
    }

    @Put("/{moduleCode}/{configCode}")
    public HttpResponse<?> update(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String moduleCode,
        @PathVariable String configCode,
        @Body @Valid PlatformConfigUpdateRequest request
    ) {
        try {
            PlatformConfig config = configService.update(tenantId, moduleCode, configCode, request);
            return HttpResponse.ok(toResponse(config));
        } catch (PlatformConfigNotFoundException e) {
            return HttpResponse.notFound();
        }
    }

    @Delete("/{moduleCode}/{configCode}")
    public HttpResponse<?> delete(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String moduleCode,
        @PathVariable String configCode
    ) {
        try {
            configService.delete(tenantId, moduleCode, configCode);
            return HttpResponse.noContent();
        } catch (PlatformConfigNotFoundException e) {
            return HttpResponse.notFound();
        }
    }

    private PlatformConfigResponse toResponse(PlatformConfig config) {
        return new PlatformConfigResponse(
            config.getId(),
            config.getTenantId(),
            config.getModuleCode(),
            config.getModuleName(),
            config.getConfigCode(),
            config.getConfigName(),
            config.getConfigValue(),
            config.getDescription(),
            config.getCreatedTime(),
            config.getUpdatedTime()
        );
    }
}
