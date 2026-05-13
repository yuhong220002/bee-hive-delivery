package com.xiaoyi.industryknowledge.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.industryknowledge.dto.CreateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.dto.IndustryKnowledgeResponse;
import com.xiaoyi.industryknowledge.dto.UpdateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.entity.IndustryKnowledge;
import com.xiaoyi.industryknowledge.exception.IndustryKnowledgeNotFoundException;
import com.xiaoyi.industryknowledge.service.IndustryKnowledgeService;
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
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller("/api/admin/v1/industry-knowledge")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class IndustryKnowledgeController {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final IndustryKnowledgeService industryKnowledgeService;

    public IndustryKnowledgeController(IndustryKnowledgeService industryKnowledgeService) {
        this.industryKnowledgeService = industryKnowledgeService;
    }

    @Get
    public HttpResponse<ApiResponse<List<IndustryKnowledgeResponse>>> list() {
        List<IndustryKnowledgeResponse> responses = industryKnowledgeService.list().stream()
            .map(this::toResponse)
            .toList();
        return HttpResponse.ok(ApiResponse.success(responses));
    }

    @Get("/{knowledgeId}")
    public HttpResponse<ApiResponse<IndustryKnowledgeResponse>> detail(@PathVariable String knowledgeId) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(industryKnowledgeService.detail(knowledgeId))));
        } catch (IndustryKnowledgeNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Post
    public HttpResponse<ApiResponse<IndustryKnowledgeResponse>> create(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid CreateIndustryKnowledgeRequest request,
        Authentication authentication
    ) {
        try {
            IndustryKnowledge created = industryKnowledgeService.create(tenantId, request, resolveOperatorName(authentication));
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(toResponse(created)));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Put("/{knowledgeId}")
    public HttpResponse<ApiResponse<IndustryKnowledgeResponse>> update(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String knowledgeId,
        @Body @Valid UpdateIndustryKnowledgeRequest request,
        Authentication authentication
    ) {
        try {
            IndustryKnowledge updated = industryKnowledgeService.update(tenantId, knowledgeId, request, resolveOperatorName(authentication));
            return HttpResponse.ok(ApiResponse.success(toResponse(updated)));
        } catch (IndustryKnowledgeNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    @Delete("/{knowledgeId}")
    public HttpResponse<ApiResponse<Void>> delete(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String knowledgeId,
        Authentication authentication
    ) {
        try {
            industryKnowledgeService.delete(tenantId, knowledgeId, resolveOperatorName(authentication));
            return HttpResponse.ok(ApiResponse.success(null));
        } catch (IndustryKnowledgeNotFoundException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    private IndustryKnowledgeResponse toResponse(IndustryKnowledge knowledge) {
        return new IndustryKnowledgeResponse(
            knowledge.getId(),
            knowledge.getQuestion(),
            knowledge.getAnswer(),
            knowledge.getCreatedTime().format(DATE_TIME_FORMATTER),
            knowledge.getUpdatedTime().format(DATE_TIME_FORMATTER)
        );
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
