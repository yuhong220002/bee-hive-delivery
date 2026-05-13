package com.xiaoyi.customertag.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.customertag.dto.AssignCustomerTagRequest;
import com.xiaoyi.customertag.dto.CustomerTagHistoryResponse;
import com.xiaoyi.customertag.dto.CustomerTagResponse;
import com.xiaoyi.customertag.dto.ReplaceCustomerTagsRequest;
import com.xiaoyi.customertag.dto.UnassignCustomerTagRequest;
import com.xiaoyi.customertag.exception.CustomerTagAssetNotFoundException;
import com.xiaoyi.customertag.exception.CustomerTagBindingNotFoundException;
import com.xiaoyi.customertag.exception.CustomerTagConflictException;
import com.xiaoyi.customertag.exception.CustomerTagNotFoundException;
import com.xiaoyi.customertag.service.CustomerTagBindingService;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.model.Page;
import io.micronaut.http.HttpMethod;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

import java.util.List;

@Controller("/api/v1/customer-assets")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class CustomerTagBindingController {
    private final CustomerTagBindingService customerTagBindingService;

    public CustomerTagBindingController(CustomerTagBindingService customerTagBindingService) {
        this.customerTagBindingService = customerTagBindingService;
    }

    @Post("/{assetId}/tags/{tagId}")
    public HttpResponse<ApiResponse<Void>> assign(
        @PathVariable String assetId,
        @PathVariable String tagId,
        @Body @Nullable AssignCustomerTagRequest request,
        Authentication authentication
    ) {
        try {
            customerTagBindingService.assignTag(assetId, tagId, authentication.getName(), request == null ? null : request.getReason());
            return HttpResponse.ok(ApiResponse.success("打标成功", null));
        } catch (CustomerTagAssetNotFoundException | CustomerTagNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (CustomerTagConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Delete(uri = "/{assetId}/tags/{tagId}", consumes = "application/json")
    public HttpResponse<ApiResponse<Void>> unassign(
        @PathVariable String assetId,
        @PathVariable String tagId,
        @Body @Nullable UnassignCustomerTagRequest request,
        Authentication authentication
    ) {
        try {
            customerTagBindingService.unassignTag(assetId, tagId, authentication.getName(), request == null ? null : request.getReason());
            return HttpResponse.ok(ApiResponse.success("取消打标成功", null));
        } catch (CustomerTagAssetNotFoundException | CustomerTagNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (CustomerTagBindingNotFoundException | CustomerTagConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Put("/{assetId}/tags")
    public HttpResponse<ApiResponse<List<CustomerTagResponse>>> replace(
        @PathVariable String assetId,
        @Body ReplaceCustomerTagsRequest request,
        Authentication authentication
    ) {
        try {
            List<CustomerTagResponse> response = customerTagBindingService
                .replaceTags(assetId, request == null ? null : request.getTagIds(), authentication.getName(), request == null ? null : request.getReason())
                .stream()
                .map(CustomerTagResponse::from)
                .toList();
            return HttpResponse.ok(ApiResponse.success(response));
        } catch (CustomerTagAssetNotFoundException | CustomerTagNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (CustomerTagConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Get("/{assetId}/tags")
    public HttpResponse<ApiResponse<List<CustomerTagResponse>>> listAssetTags(@PathVariable String assetId) {
        try {
            List<CustomerTagResponse> response = customerTagBindingService.listAssetTags(assetId).stream()
                .map(CustomerTagResponse::from)
                .toList();
            return HttpResponse.ok(ApiResponse.success(response));
        } catch (CustomerTagAssetNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Get("/{assetId}/tag-history")
    public HttpResponse<ApiResponse<Page<CustomerTagHistoryResponse>>> listHistory(
        @PathVariable String assetId,
        @QueryValue(defaultValue = "0") Integer page,
        @QueryValue(defaultValue = "20") Integer size
    ) {
        try {
            Page<CustomerTagHistoryResponse> response = customerTagBindingService.listHistory(assetId, page, size)
                .map(CustomerTagHistoryResponse::from);
            return HttpResponse.ok(ApiResponse.success(response));
        } catch (CustomerTagAssetNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }
}
