package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.ExternalSyncExecuteResponse;
import com.xiaoyi.aimodel.dto.ExternalSyncStatusResponse;
import com.xiaoyi.aimodel.exception.AiExternalSyncConflictException;
import com.xiaoyi.aimodel.exception.AiExternalSyncException;
import com.xiaoyi.aimodel.exception.AiPermissionDeniedException;
import com.xiaoyi.aimodel.service.ExternalSyncService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

@Controller("/api/v1/ai/external-sync")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class ExternalSyncController {
    private static final String SUPER_ADMIN_ROLE = "super_admin";

    private final ExternalSyncService externalSyncService;

    public ExternalSyncController(ExternalSyncService externalSyncService) {
        this.externalSyncService = externalSyncService;
    }

    @Post("/execute")
    public HttpResponse<ApiResponse<ExternalSyncExecuteResponse>> execute(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Header("X-Request-Id") @Nullable String requestId,
        Authentication authentication
    ) {
        try {
            requireSystemAdmin(tenantId, authentication);
            ExternalSyncExecuteResponse response = externalSyncService.execute(tenantId, authentication.getName(), requestId);
            return HttpResponse.ok(ApiResponse.success(response));
        } catch (AiExternalSyncConflictException ex) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, ex.getMessage()));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        } catch (AiExternalSyncException ex) {
            return HttpResponse.serverError(ApiResponse.error(500, ex.getMessage()));
        }
    }

    @Get("/status")
    public HttpResponse<ApiResponse<ExternalSyncStatusResponse>> status(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        Authentication authentication
    ) {
        try {
            requireSystemAdmin(tenantId, authentication);
            ExternalSyncStatusResponse response = externalSyncService.getStatus(tenantId);
            return HttpResponse.ok(ApiResponse.success(response));
        } catch (AiPermissionDeniedException ex) {
            return HttpResponse.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(403, ex.getMessage()));
        } catch (AiExternalSyncException ex) {
            return HttpResponse.serverError(ApiResponse.error(500, ex.getMessage()));
        }
    }

    private void requireSystemAdmin(String tenantId, Authentication authentication) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            throw new AiPermissionDeniedException("Only system tenant can execute external metadata sync");
        }
        Object roleIdObj = authentication.getAttributes().get("roleId");
        String roleId = roleIdObj == null ? "" : roleIdObj.toString();
        if (!SUPER_ADMIN_ROLE.equals(roleId)) {
            throw new AiPermissionDeniedException("Only system tenant admin can execute external metadata sync");
        }
    }
}
