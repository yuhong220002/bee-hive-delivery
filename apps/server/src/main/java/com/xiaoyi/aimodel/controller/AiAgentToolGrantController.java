package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiAgentToolGrantResponse;
import com.xiaoyi.aimodel.dto.AiAgentToolGrantUpsertRequest;
import com.xiaoyi.aimodel.service.AiAgentToolGrantService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Put;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.util.List;

@Controller("/api/v1/ai/agents/{agentId}/tool-grants")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiAgentToolGrantController {
    private final AiAgentToolGrantService grantService;

    public AiAgentToolGrantController(AiAgentToolGrantService grantService) {
        this.grantService = grantService;
    }

    @Get
    public ApiResponse<List<AiAgentToolGrantResponse>> list(@PathVariable String agentId) {
        return ApiResponse.success(grantService.listByAgent(agentId).stream().map(AiAgentToolGrantResponse::from).toList());
    }

    @Put
    public ApiResponse<List<AiAgentToolGrantResponse>> replace(
        @PathVariable String agentId,
        @Body @Valid AiAgentToolGrantUpsertRequest request
    ) {
        return ApiResponse.success(grantService.replaceByAgent(agentId, request.grants()).stream().map(AiAgentToolGrantResponse::from).toList());
    }

    @Delete("/{toolCode}")
    public HttpResponse<ApiResponse<Void>> delete(@PathVariable String agentId, @PathVariable String toolCode) {
        grantService.remove(agentId, toolCode);
        return HttpResponse.ok(ApiResponse.success(null));
    }
}
