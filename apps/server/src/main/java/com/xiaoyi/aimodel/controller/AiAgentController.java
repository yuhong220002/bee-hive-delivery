package com.xiaoyi.aimodel.controller;

import com.xiaoyi.aimodel.dto.AiAgentCreateRequest;
import com.xiaoyi.aimodel.dto.AiAgentResponse;
import com.xiaoyi.aimodel.dto.AiAgentUpdateRequest;
import com.xiaoyi.aimodel.dto.AiStatusUpdateRequest;
import com.xiaoyi.aimodel.entity.AiAgent;
import com.xiaoyi.aimodel.exception.AiAgentConflictException;
import com.xiaoyi.aimodel.exception.AiAgentNotFoundException;
import com.xiaoyi.aimodel.exception.AiPersonaNotFoundException;
import com.xiaoyi.aimodel.exception.AiReplyStyleNotFoundException;
import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Patch;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.util.List;

@Controller("/api/v1/ai/agents")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AiAgentController {
    private final AiAgentService agentService;

    public AiAgentController(AiAgentService agentService) {
        this.agentService = agentService;
    }

    @Post
    public HttpResponse<ApiResponse<AiAgentResponse>> create(@Body @Valid AiAgentCreateRequest request) {
        try {
            AiAgent created = agentService.create(new AiAgentService.CreateAgentCommand(
                request.agentCode(),
                request.agentName(),
                request.personaId(),
                request.replyStyleId(),
                request.description()
            ));
            return HttpResponse.status(HttpStatus.CREATED).body(ApiResponse.success(toResponse(created)));
        } catch (AiAgentConflictException ex) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, ex.getMessage()));
        } catch (AiPersonaNotFoundException ex) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, ex.getMessage()));
        } catch (AiReplyStyleNotFoundException ex) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, ex.getMessage()));
        }
    }

    @Get
    public ApiResponse<List<AiAgentResponse>> list() {
        return ApiResponse.success(agentService.listAll().stream().map(this::toResponse).toList());
    }

    @Get("/{agentId}")
    public HttpResponse<ApiResponse<AiAgentResponse>> getById(@PathVariable String agentId) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(agentService.getById(agentId))));
        } catch (AiAgentNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        }
    }

    @Put("/{agentId}")
    public HttpResponse<ApiResponse<AiAgentResponse>> update(
        @PathVariable String agentId,
        @Body @Valid AiAgentUpdateRequest request
    ) {
        if (Boolean.TRUE.equals(request.clearReplyStyle()) && request.replyStyleId() != null) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, "clearReplyStyle and replyStyleId cannot be used together"));
        }
        try {
            AiAgent updated = agentService.update(agentId, new AiAgentService.UpdateAgentCommand(
                request.agentName(),
                request.personaId(),
                request.replyStyleId(),
                Boolean.TRUE.equals(request.clearReplyStyle()),
                request.description()
            ));
            return HttpResponse.ok(ApiResponse.success(toResponse(updated)));
        } catch (AiAgentNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        } catch (AiPersonaNotFoundException ex) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, ex.getMessage()));
        } catch (AiReplyStyleNotFoundException ex) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(400, ex.getMessage()));
        }
    }

    @Patch("/{agentId}/status")
    public HttpResponse<ApiResponse<AiAgentResponse>> updateStatus(
        @PathVariable String agentId,
        @Body @Valid AiStatusUpdateRequest request
    ) {
        try {
            return HttpResponse.ok(ApiResponse.success(toResponse(agentService.updateStatus(agentId, request.status()))));
        } catch (AiAgentNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        }
    }

    private AiAgentResponse toResponse(AiAgent agent) {
        return new AiAgentResponse(
            agent.getId(),
            agent.getTenantId(),
            agent.getAgentCode(),
            agent.getAgentName(),
            agent.getPersonaId(),
            agent.getReplyStyleId(),
            agent.getStatus(),
            agent.getDescription(),
            agent.getCreatedTime(),
            agent.getUpdatedTime()
        );
    }
}
