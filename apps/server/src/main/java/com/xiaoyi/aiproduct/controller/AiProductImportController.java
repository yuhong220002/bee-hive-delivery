package com.xiaoyi.aiproduct.controller;

import com.xiaoyi.aiproduct.dto.AiProductImportResponse;
import com.xiaoyi.aiproduct.exception.AiProductImportException;
import com.xiaoyi.aiproduct.service.AiProductImportService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Part;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.multipart.CompletedFileUpload;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

@Controller("/api/admin/v1/ai-products")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiProductImportController {
    private final AiProductImportService aiProductImportService;

    public AiProductImportController(AiProductImportService aiProductImportService) {
        this.aiProductImportService = aiProductImportService;
    }

    @Post("/import")
    public HttpResponse<ApiResponse<AiProductImportResponse>> importProducts(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Part("file") CompletedFileUpload file,
        Authentication authentication
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(aiProductImportService.importFile(tenantId, resolveOperatorName(authentication), file)));
        } catch (AiProductImportException e) {
            return HttpResponse.badRequest(new ApiResponse<>(400, e.getMessage(), e.getResponse()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    private static String resolveOperatorName(Authentication authentication) {
        Object nickname = authentication.getAttributes().get("nickname");
        if (nickname instanceof String nicknameValue && !nicknameValue.isBlank()) {
            return nicknameValue.trim();
        }
        Object username = authentication.getAttributes().get("username");
        if (username instanceof String usernameValue && !usernameValue.isBlank()) {
            return usernameValue.trim();
        }
        return authentication.getName();
    }
}
