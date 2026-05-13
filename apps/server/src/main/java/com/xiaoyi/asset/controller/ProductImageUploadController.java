package com.xiaoyi.asset.controller;

import com.xiaoyi.asset.dto.CreateProductImagePresignRequest;
import com.xiaoyi.asset.dto.ProductImagePresignResponse;
import com.xiaoyi.asset.service.ProductImageUploadService;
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
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

@Controller("/api/admin/v1/ai-products/images")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class ProductImageUploadController {
    private final ProductImageUploadService productImageUploadService;

    public ProductImageUploadController(ProductImageUploadService productImageUploadService) {
        this.productImageUploadService = productImageUploadService;
    }

    @Post("/presign")
    public HttpResponse<ApiResponse<ProductImagePresignResponse>> generatePresignedUrl(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid CreateProductImagePresignRequest request,
        Authentication authentication
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(
                productImageUploadService.generatePresignedUrl(tenantId, request, resolveOperatorName(authentication))
            ));
        } catch (IllegalArgumentException | IllegalStateException e) {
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
