package com.xiaoyi.customertag.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.customertag.dto.CreateCustomerTagGroupRequest;
import com.xiaoyi.customertag.dto.CustomerTagGroupResponse;
import com.xiaoyi.customertag.dto.UpdateCustomerTagGroupRequest;
import com.xiaoyi.customertag.entity.CustomerTagGroup;
import com.xiaoyi.customertag.exception.CustomerTagConflictException;
import com.xiaoyi.customertag.exception.CustomerTagGroupNotFoundException;
import com.xiaoyi.customertag.service.CustomerTagGroupService;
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

@Controller("/api/v1/customer-tag-groups")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class CustomerTagGroupController {
    private final CustomerTagGroupService customerTagGroupService;

    public CustomerTagGroupController(CustomerTagGroupService customerTagGroupService) {
        this.customerTagGroupService = customerTagGroupService;
    }

    @Post
    public HttpResponse<ApiResponse<CustomerTagGroupResponse>> create(@Body CreateCustomerTagGroupRequest request) {
        try {
            CustomerTagGroup created = customerTagGroupService.create(request);
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(CustomerTagGroupResponse.from(created)));
        } catch (CustomerTagConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Put("/{groupId}")
    public HttpResponse<ApiResponse<CustomerTagGroupResponse>> update(@PathVariable String groupId, @Body UpdateCustomerTagGroupRequest request) {
        try {
            CustomerTagGroup updated = customerTagGroupService.update(groupId, request);
            return HttpResponse.ok(ApiResponse.success(CustomerTagGroupResponse.from(updated)));
        } catch (CustomerTagGroupNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Get
    public HttpResponse<ApiResponse<Page<CustomerTagGroupResponse>>> list(
        @QueryValue(defaultValue = "0") Integer page,
        @QueryValue(defaultValue = "20") Integer size,
        @QueryValue Optional<Boolean> enabled
    ) {
        Page<CustomerTagGroupResponse> response = customerTagGroupService.list(page, size, enabled.orElse(null))
            .map(CustomerTagGroupResponse::from);
        return HttpResponse.ok(ApiResponse.success(response));
    }

    @Get("/{groupId}")
    public HttpResponse<ApiResponse<CustomerTagGroupResponse>> detail(@PathVariable String groupId) {
        try {
            return HttpResponse.ok(ApiResponse.success(CustomerTagGroupResponse.from(customerTagGroupService.detail(groupId))));
        } catch (CustomerTagGroupNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }
}
