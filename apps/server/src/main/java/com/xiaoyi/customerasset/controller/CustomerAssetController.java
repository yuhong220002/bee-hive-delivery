package com.xiaoyi.customerasset.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.customerasset.dto.CreateCustomerAssetRequest;
import com.xiaoyi.customerasset.dto.CustomerAssetResponse;
import com.xiaoyi.customerasset.dto.UpdateCustomerAssetRequest;
import com.xiaoyi.customerasset.dto.UpdateCustomerAssetStatusRequest;
import com.xiaoyi.customerasset.entity.CustomerAsset;
import com.xiaoyi.customerasset.enums.CustomerAssetStatus;
import com.xiaoyi.customerasset.exception.CustomerAssetNotFoundException;
import com.xiaoyi.customerasset.exception.DuplicateContactException;
import com.xiaoyi.customerasset.exception.InvalidStatusTransitionException;
import com.xiaoyi.customerasset.service.CustomerAssetService;
import io.micronaut.data.model.Page;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Patch;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

import java.util.Optional;

@Controller("/api/v1/customer-assets")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class CustomerAssetController {
    private final CustomerAssetService customerAssetService;

    public CustomerAssetController(CustomerAssetService customerAssetService) {
        this.customerAssetService = customerAssetService;
    }

    @Post
    public HttpResponse<ApiResponse<CustomerAssetResponse>> create(@Body CreateCustomerAssetRequest request) {
        try {
            CustomerAsset saved = customerAssetService.create(request);
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(CustomerAssetResponse.from(saved)));
        } catch (DuplicateContactException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Put("/{assetId}")
    public HttpResponse<ApiResponse<CustomerAssetResponse>> update(
        @PathVariable String assetId,
        @Body UpdateCustomerAssetRequest request
    ) {
        try {
            CustomerAsset updated = customerAssetService.update(assetId, request);
            return HttpResponse.ok(ApiResponse.success(CustomerAssetResponse.from(updated)));
        } catch (CustomerAssetNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (DuplicateContactException | InvalidStatusTransitionException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Get
    public HttpResponse<ApiResponse<Page<CustomerAssetResponse>>> list(
        @QueryValue(defaultValue = "0") Integer page,
        @QueryValue(defaultValue = "20") Integer size,
        @QueryValue Optional<CustomerAssetStatus> status,
        @QueryValue Optional<String> mobile,
        @QueryValue Optional<String> email
    ) {
        Page<CustomerAssetResponse> result = customerAssetService
            .list(page, size, status.orElse(null), mobile.orElse(null), email.orElse(null))
            .map(CustomerAssetResponse::from);
        return HttpResponse.ok(ApiResponse.success(result));
    }

    @Get("/{assetId}")
    public HttpResponse<ApiResponse<CustomerAssetResponse>> detail(@PathVariable String assetId) {
        try {
            CustomerAsset entity = customerAssetService.getById(assetId);
            return HttpResponse.ok(ApiResponse.success(CustomerAssetResponse.from(entity)));
        } catch (CustomerAssetNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Patch("/{assetId}/status")
    public HttpResponse<ApiResponse<CustomerAssetResponse>> updateStatus(
        @PathVariable String assetId,
        @Body UpdateCustomerAssetStatusRequest request
    ) {
        try {
            CustomerAsset updated = customerAssetService.updateStatus(assetId, request == null ? null : request.getStatus());
            return HttpResponse.ok(ApiResponse.success(CustomerAssetResponse.from(updated)));
        } catch (CustomerAssetNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (InvalidStatusTransitionException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }
}
