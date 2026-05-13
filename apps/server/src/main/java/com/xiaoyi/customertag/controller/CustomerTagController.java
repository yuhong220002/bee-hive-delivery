package com.xiaoyi.customertag.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.customertag.dto.CreateCustomerTagRequest;
import com.xiaoyi.customertag.dto.CustomerTagResponse;
import com.xiaoyi.customertag.dto.UpdateCustomerTagRequest;
import com.xiaoyi.customertag.entity.CustomerTag;
import com.xiaoyi.customertag.exception.CustomerTagConflictException;
import com.xiaoyi.customertag.exception.CustomerTagGroupNotFoundException;
import com.xiaoyi.customertag.exception.CustomerTagNotFoundException;
import com.xiaoyi.customertag.service.CustomerTagService;
import io.micronaut.data.model.Page;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

import java.util.Optional;

@Controller("/api/v1/customer-tags")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class CustomerTagController {
    private final CustomerTagService customerTagService;

    public CustomerTagController(CustomerTagService customerTagService) {
        this.customerTagService = customerTagService;
    }

    @Post
    public HttpResponse<ApiResponse<CustomerTagResponse>> create(@Body CreateCustomerTagRequest request) {
        try {
            CustomerTag created = customerTagService.create(request);
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(CustomerTagResponse.from(created)));
        } catch (CustomerTagConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (CustomerTagGroupNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Put("/{tagId}")
    public HttpResponse<ApiResponse<CustomerTagResponse>> update(@PathVariable String tagId, @Body UpdateCustomerTagRequest request) {
        try {
            CustomerTag updated = customerTagService.update(tagId, request);
            return HttpResponse.ok(ApiResponse.success(CustomerTagResponse.from(updated)));
        } catch (CustomerTagNotFoundException | CustomerTagGroupNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Get
    public HttpResponse<ApiResponse<Page<CustomerTagResponse>>> list(
        @QueryValue(defaultValue = "0") Integer page,
        @QueryValue(defaultValue = "20") Integer size,
        @QueryValue Optional<String> groupId,
        @QueryValue Optional<Boolean> enabled
    ) {
        try {
            Page<CustomerTagResponse> response = customerTagService.list(page, size, groupId.orElse(null), enabled.orElse(null))
                .map(CustomerTagResponse::from);
            return HttpResponse.ok(ApiResponse.success(response));
        } catch (CustomerTagGroupNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Get("/{tagId}")
    public HttpResponse<ApiResponse<CustomerTagResponse>> detail(@PathVariable String tagId) {
        try {
            return HttpResponse.ok(ApiResponse.success(CustomerTagResponse.from(customerTagService.detail(tagId))));
        } catch (CustomerTagNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }
}
