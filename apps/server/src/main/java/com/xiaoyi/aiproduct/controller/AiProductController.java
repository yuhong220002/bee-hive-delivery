package com.xiaoyi.aiproduct.controller;

import com.xiaoyi.aiproduct.dto.AiProductResponse;
import com.xiaoyi.aiproduct.dto.CreateAiProductRequest;
import com.xiaoyi.aiproduct.dto.UpdateAiProductRequest;
import com.xiaoyi.aiproduct.entity.AiProduct;
import com.xiaoyi.aiproduct.enums.AiProductStatus;
import com.xiaoyi.aiproduct.exception.AiProductConflictException;
import com.xiaoyi.aiproduct.exception.AiProductNotFoundException;
import com.xiaoyi.aiproduct.service.AiProductService;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Controller("/api/admin/v1/ai-products")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiProductController {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final AiProductService aiProductService;

    public AiProductController(AiProductService aiProductService) {
        this.aiProductService = aiProductService;
    }

    @Get
    public HttpResponse<ApiResponse<List<AiProductResponse>>> list(
        @QueryValue Optional<String> keyword,
        @QueryValue Optional<AiProductStatus> status
    ) {
        List<AiProductResponse> responses = aiProductService.list(keyword.orElse(null), status.orElse(null))
            .stream()
            .map(this::toResponse)
            .toList();
        return HttpResponse.ok(ApiResponse.success(responses));
    }

    @Get("/{productId}")
    public HttpResponse<ApiResponse<AiProductResponse>> detail(@PathVariable String productId) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(aiProductService.detail(productId))));
        } catch (AiProductNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Post
    public HttpResponse<ApiResponse<AiProductResponse>> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid CreateAiProductRequest request,
        Authentication authentication
    ) {
        try {
            return HttpResponse.status(HttpStatus.CREATED)
                .body(ApiResponse.success(toResponse(aiProductService.create(tenantId, request, resolveOperatorName(authentication)))));
        } catch (AiProductConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Put("/{productId}")
    public HttpResponse<ApiResponse<AiProductResponse>> update(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String productId,
        @Body @Valid UpdateAiProductRequest request,
        Authentication authentication
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(
                toResponse(aiProductService.update(tenantId, productId, request, resolveOperatorName(authentication)))
            ));
        } catch (AiProductNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (AiProductConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Delete("/{productId}")
    public HttpResponse<ApiResponse<Void>> delete(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String productId,
        Authentication authentication
    ) {
        try {
            aiProductService.delete(tenantId, productId, resolveOperatorName(authentication));
            return HttpResponse.ok(ApiResponse.success(null));
        } catch (AiProductNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    private AiProductResponse toResponse(AiProduct product) {
        return new AiProductResponse(
            product.getId(),
            product.getPhotoAssetId(),
            product.getPhotoUrl(),
            product.getName(),
            product.getDescription(),
            formatAmount(product.getPricingAmount()),
            formatAmount(product.getPriceRedlineAmount()),
            product.getCreatorName(),
            product.getUpdatedTime().format(DATE_FORMATTER),
            product.getProductLink(),
            aiProductService.deserializeKeywords(product.getTriggerKeywords()),
            product.getStatus().name(),
            product.getSource().name()
        );
    }

    private static String formatAmount(BigDecimal amount) {
        return "¥" + amount.stripTrailingZeros().toPlainString();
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
