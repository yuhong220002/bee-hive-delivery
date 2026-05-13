package com.xiaoyi.integration.fusion.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.integration.fusion.dto.*;
import com.xiaoyi.integration.fusion.exception.FusionOperationException;
import com.xiaoyi.integration.fusion.service.CustomerFusionService;
import com.xiaoyi.integration.fusion.service.FusionErrorLogService;
import com.xiaoyi.integration.fusion.service.OrderFusionService;
import com.xiaoyi.integration.fusion.service.TagBindingReplayService;
import com.xiaoyi.integration.fusion.service.TagDefinitionFusionService;
import io.micronaut.data.model.Page;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Patch;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

import java.util.ArrayList;
import java.util.List;

@Controller("/api/v1/fusion")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class FusionController {
    private final TenantContextAccessor tenantContextAccessor;
    private final TagDefinitionFusionService tagDefinitionFusionService;
    private final CustomerFusionService customerFusionService;
    private final TagBindingReplayService tagBindingReplayService;
    private final OrderFusionService orderFusionService;
    private final FusionErrorLogService fusionErrorLogService;

    public FusionController(
        TenantContextAccessor tenantContextAccessor,
        TagDefinitionFusionService tagDefinitionFusionService,
        CustomerFusionService customerFusionService,
        TagBindingReplayService tagBindingReplayService,
        OrderFusionService orderFusionService,
        FusionErrorLogService fusionErrorLogService
    ) {
        this.tenantContextAccessor = tenantContextAccessor;
        this.tagDefinitionFusionService = tagDefinitionFusionService;
        this.customerFusionService = customerFusionService;
        this.tagBindingReplayService = tagBindingReplayService;
        this.orderFusionService = orderFusionService;
        this.fusionErrorLogService = fusionErrorLogService;
    }

    @Post("/tag-definition")
    public HttpResponse<ApiResponse<FusionCountResponse>> tagDefinition(@Body FusionTagDefinitionRequest request) {
        int successCount = tagDefinitionFusionService.fuse(request.sourceType(), request.rawRecordIds());
        return HttpResponse.ok(ApiResponse.success(new FusionCountResponse(successCount, 0)));
    }

    @Post("/customer")
    public HttpResponse<ApiResponse<CustomerFusionResponse>> customer(@Body CustomerFusionRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(customerFusionService.fuse(
                tenantContextAccessor.getRequiredTenantId(),
                request.sourceType(),
                request.rawRecordId())));
        } catch (FusionOperationException e) {
            return error(e);
        }
    }

    @Post("/customer/batch")
    public HttpResponse<ApiResponse<CustomerBatchFusionResponse>> customerBatch(@Body CustomerBatchFusionRequest request) {
        int successCount = 0;
        int failureCount = 0;
        List<CustomerBatchFusionItemResponse> results = new ArrayList<>();
        boolean stopOnError = request.stopOnError() != null && request.stopOnError();
        boolean includeTagBindings = request.includeTagBindings() != null && request.includeTagBindings();
        for (String rawRecordId : request.rawRecordIds()) {
            try {
                CustomerFusionResponse response = customerFusionService.fuse(tenantContextAccessor.getRequiredTenantId(), request.sourceType(), rawRecordId);
                successCount++;
                results.add(new CustomerBatchFusionItemResponse(rawRecordId, true, response.assetId()));
                if (includeTagBindings) {
                    tagBindingReplayService.replay(request.sourceType(), rawRecordId);
                }
            } catch (FusionOperationException e) {
                failureCount++;
                results.add(new CustomerBatchFusionItemResponse(rawRecordId, false, null));
                if (stopOnError) {
                    break;
                }
            }
        }
        return HttpResponse.ok(ApiResponse.success(new CustomerBatchFusionResponse(successCount, failureCount, results)));
    }

    @Post("/tag-binding")
    public HttpResponse<ApiResponse<TagBindingReplayResponse>> tagBinding(@Body TagBindingReplayRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(tagBindingReplayService.replay(request.sourceType(), request.rawRecordId())));
        } catch (FusionOperationException e) {
            return error(e);
        }
    }

    @Post("/tag-binding/batch")
    public HttpResponse<ApiResponse<TagBindingBatchReplayResponse>> tagBindingBatch(@Body TagBindingBatchReplayRequest request) {
        int successCount = 0;
        int failureCount = 0;
        List<TagBindingBatchReplayItemResponse> results = new ArrayList<>();
        boolean stopOnError = request.stopOnError() != null && request.stopOnError();
        for (String rawRecordId : request.rawRecordIds()) {
            try {
                TagBindingReplayResponse response = tagBindingReplayService.replay(request.sourceType(), rawRecordId);
                successCount++;
                results.add(new TagBindingBatchReplayItemResponse(rawRecordId, true, response.bindingCount()));
            } catch (FusionOperationException e) {
                failureCount++;
                results.add(new TagBindingBatchReplayItemResponse(rawRecordId, false, 0));
                if (stopOnError) {
                    break;
                }
            }
        }
        return HttpResponse.ok(ApiResponse.success(new TagBindingBatchReplayResponse(successCount, failureCount, results)));
    }

    @Post("/order")
    public HttpResponse<ApiResponse<OrderFusionResponse>> order(@Body OrderFusionRequest request) {
        try {
            return HttpResponse.ok(ApiResponse.success(orderFusionService.fuse(request.rawRecordId())));
        } catch (FusionOperationException e) {
            return error(e);
        }
    }

    @Post("/order/batch")
    public HttpResponse<ApiResponse<OrderBatchFusionResponse>> orderBatch(@Body OrderBatchFusionRequest request) {
        int successCount = 0;
        int failureCount = 0;
        List<OrderBatchFusionItemResponse> results = new ArrayList<>();
        boolean stopOnError = request.stopOnError() != null && request.stopOnError();
        for (String rawRecordId : request.rawRecordIds()) {
            try {
                OrderFusionResponse response = orderFusionService.fuse(rawRecordId);
                successCount++;
                results.add(new OrderBatchFusionItemResponse(rawRecordId, true, response.orderId()));
            } catch (FusionOperationException e) {
                failureCount++;
                results.add(new OrderBatchFusionItemResponse(rawRecordId, false, null));
                if (stopOnError) {
                    break;
                }
            }
        }
        return HttpResponse.ok(ApiResponse.success(new OrderBatchFusionResponse(successCount, failureCount, results)));
    }

    @Get("/errors")
    public HttpResponse<ApiResponse<Page<FusionErrorLogResponse>>> errors(
        @QueryValue(defaultValue = "0") Integer page,
        @QueryValue(defaultValue = "20") Integer size,
        @QueryValue(defaultValue = "") String sourceType,
        @QueryValue(defaultValue = "") String resourceType,
        @QueryValue(defaultValue = "") String resolved
    ) {
        Boolean resolvedValue = resolved.isBlank() ? null : Boolean.valueOf(resolved);
        Page<FusionErrorLogResponse> result = fusionErrorLogService.search(
                page,
                size,
                sourceType.isBlank() ? null : sourceType,
                resourceType.isBlank() ? null : resourceType,
                resolvedValue)
            .map(FusionErrorLogResponse::from);
        return HttpResponse.ok(ApiResponse.success(result));
    }

    @Patch("/errors/{id}/resolve")
    public HttpResponse<ApiResponse<FusionErrorLogResponse>> resolve(@PathVariable String id, Authentication authentication) {
        try {
            return HttpResponse.ok(ApiResponse.success(FusionErrorLogResponse.from(fusionErrorLogService.resolve(id, authentication.getName()))));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    private <T> HttpResponse<ApiResponse<T>> error(FusionOperationException e) {
        return HttpResponse.status(HttpStatus.valueOf(e.getHttpStatus()))
            .body(ApiResponse.error(e.getHttpStatus(), e.getErrorCode() + ": " + e.getMessage()));
    }
}
