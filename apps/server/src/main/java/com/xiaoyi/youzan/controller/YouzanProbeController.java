package com.xiaoyi.youzan.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.youzan.dto.YouzanProbeResultResponse;
import com.xiaoyi.youzan.dto.YouzanProbeSummaryResponse;
import com.xiaoyi.youzan.service.YouzanProbeService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.http.exceptions.HttpStatusException;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import lombok.RequiredArgsConstructor;

@Controller("/api/v1/youzan/probe")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class YouzanProbeController {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final YouzanProbeService youzanProbeService;

    @Get("/all")
    public HttpResponse<ApiResponse<YouzanProbeSummaryResponse>> probeAll(
        @Header(TenantConstants.TENANT_HEADER) String tenantId
    ) {
        return HttpResponse.ok(ApiResponse.success(youzanProbeService.probeAll(tenantId)));
    }

    @Get("/orders")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeOrders(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "startCreated", defaultValue = "") String startCreated,
        @QueryValue(value = "endCreated", defaultValue = "") String endCreated,
        @QueryValue(value = "pageNo", defaultValue = "1") Integer pageNo,
        @QueryValue(value = "pageSize", defaultValue = "20") Integer pageSize
    ) {
        return HttpResponse.ok(ApiResponse.success(youzanProbeService.probeOrders(
            tenantId,
            startCreated.isBlank() ? null : startCreated,
            endCreated.isBlank() ? null : endCreated,
            pageNo,
            pageSize
        )));
    }

    @Get("/customers")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeCustomers(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "phone", defaultValue = "13800138000") String phone
    ) {
        return HttpResponse.ok(ApiResponse.success(youzanProbeService.probeCustomers(tenantId, phone)));
    }

    @Get("/customer-list-yzopenid")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeCustomerListByYzOpenIds(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "yzOpenIds", defaultValue = "[\"8L921zmy644509229645889536\"]") String yzOpenIds
    ) {
        return HttpResponse.ok(ApiResponse.success(youzanProbeService.probeCustomerListByYzOpenIds(tenantId, yzOpenIds)));
    }

    @Get("/customer-list")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeCustomerList(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "isMember", defaultValue = "") String isMember,
        @QueryValue(value = "createdAtStart", defaultValue = "") String createdAtStart,
        @QueryValue(value = "createdAtEnd", defaultValue = "") String createdAtEnd,
        @QueryValue(value = "pageNo", defaultValue = "1") Integer pageNo,
        @QueryValue(value = "pageSize", defaultValue = "20") Integer pageSize,
        @QueryValue(value = "createdMemberAtStart", defaultValue = "") String createdMemberAtStart,
        @QueryValue(value = "createdMemberAtEnd", defaultValue = "") String createdMemberAtEnd,
        @QueryValue(value = "tagIds", defaultValue = "") String tagIds,
        @QueryValue(value = "hasMobile", defaultValue = "") String hasMobile
    ) {
        return HttpResponse.ok(ApiResponse.success(
            youzanProbeService.probeCustomerList(
                tenantId,
                parseShort(isMember),
                parseLong(createdAtStart),
                parseLong(createdAtEnd),
                pageNo,
                pageSize,
                parseLong(createdMemberAtStart),
                parseLong(createdMemberAtEnd),
                parseTagIds(tagIds),
                parseBoolean(hasMobile)
            )
        ));
    }

    @Get("/external-user-id")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeExternalUserId(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "yzOpenId", defaultValue = "2tkmWli51484329375938654208") String yzOpenId
    ) {
        return HttpResponse.ok(ApiResponse.success(youzanProbeService.probeExternalUserId(tenantId, yzOpenId)));
    }

    @Get("/customer-detail")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeCustomerDetail(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "accountId", defaultValue = "18366607767") String accountId,
        @QueryValue(value = "accountType", defaultValue = "2") Integer accountType,
        @QueryValue(value = "fields", defaultValue = "user_base,tags,benefit_cards") String fields
    ) {
        return HttpResponse.ok(ApiResponse.success(
            youzanProbeService.probeCustomerDetail(tenantId, accountId, accountType, fields)
        ));
    }

    @Get("/tags")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeTags(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "yzOpenId", defaultValue = "test-yz-open-id") String yzOpenId
    ) {
        return HttpResponse.ok(ApiResponse.success(youzanProbeService.probeTags(tenantId, yzOpenId)));
    }

    @Get("/tag-category-list")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeTagCategoryList(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "tagCategoryName", defaultValue = "") String tagCategoryName,
        @QueryValue(value = "page", defaultValue = "1") Integer page,
        @QueryValue(value = "pageSize", defaultValue = "20") Integer pageSize
    ) {
        return HttpResponse.ok(ApiResponse.success(
            youzanProbeService.probeTagCategoryList(tenantId, tagCategoryName, page, pageSize)
        ));
    }

    @Get("/tag-category-get")
    public HttpResponse<ApiResponse<YouzanProbeResultResponse>> probeTagCategoryGet(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "tagCategoryId", defaultValue = "385954") Long tagCategoryId
    ) {
        return HttpResponse.ok(ApiResponse.success(
            youzanProbeService.probeTagCategoryGet(tenantId, tagCategoryId)
        ));
    }

    private Short parseShort(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (!"0".equals(value) && !"1".equals(value)) {
            throw new HttpStatusException(HttpStatus.BAD_REQUEST, "isMember must be 0 or 1");
        }
        return Short.valueOf(value);
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw new HttpStatusException(HttpStatus.BAD_REQUEST, "time filters must be integer epoch seconds");
        }
    }

    private Boolean parseBoolean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (!"true".equals(value) && !"false".equals(value)) {
            throw new HttpStatusException(HttpStatus.BAD_REQUEST, "hasMobile must be true or false");
        }
        return Boolean.valueOf(value);
    }

    private String parseTagIds(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            JsonNode node = OBJECT_MAPPER.readTree(value);
            if (!node.isArray()) {
                throw new HttpStatusException(HttpStatus.BAD_REQUEST, "tagIds must be a JSON array string");
            }
            return value;
        } catch (HttpStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new HttpStatusException(HttpStatus.BAD_REQUEST, "tagIds must be a JSON array string");
        }
    }

}
