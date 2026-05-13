package com.xiaoyi.juzi.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.aimodel.exception.AiModelNotFoundException;
import com.xiaoyi.aimodel.exception.AiProviderNotFoundException;
import com.xiaoyi.juzi.dto.JuziAgentBindingResponse;
import com.xiaoyi.juzi.dto.JuziAgentBindingStatusUpdateRequest;
import com.xiaoyi.juzi.dto.JuziAgentBindingUpsertRequest;
import com.xiaoyi.juzi.entity.JuziAgentBinding;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Patch;
import io.micronaut.http.annotation.Put;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;
import jakarta.inject.Inject;

import java.util.List;

@Controller("/api/v1/juzi/agent-bindings")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class JuziAgentBindingController {
    private final JuziAgentBindingService bindingService;
    private final AiAgentService agentService;
    private final JuziWecomAccountBindingRepository wecomBindingRepository;

    @Inject
    public JuziAgentBindingController(JuziAgentBindingService bindingService, AiAgentService agentService, JuziWecomAccountBindingRepository wecomBindingRepository) {
        this.bindingService = bindingService;
        this.agentService = agentService;
        this.wecomBindingRepository = wecomBindingRepository;
    }

    public JuziAgentBindingController(JuziAgentBindingService bindingService) {
        this(bindingService, null, null);
    }

    private JuziAgentBindingResponse toResponse(JuziAgentBinding binding) {
        String agentName = agentService == null ? null : agentService.findById(binding.getAgentId())
            .map(agent -> agent.getAgentName())
            .orElse(null);
        String botNickName = wecomBindingRepository == null ? null
            : wecomBindingRepository.findById(binding.getBindingId())
                .map(wb -> wb.getBotNickName())
                .orElse(null);
        return JuziAgentBindingResponse.from(binding, agentName, botNickName);
    }

    @Get
    public HttpResponse<ApiResponse<List<JuziAgentBindingResponse>>> list() {
        List<JuziAgentBindingResponse> responses = bindingService.findAllByCurrentTenant().stream()
            .map(this::toResponse)
            .toList();
        return HttpResponse.ok(ApiResponse.success(responses));
    }

    @Put("/{bindingId}")
    public HttpResponse<ApiResponse<JuziAgentBindingResponse>> upsert(
        @PathVariable String bindingId,
        @Body @Valid JuziAgentBindingUpsertRequest request
    ) {
        try {
            JuziAgentBinding binding = bindingService.createOrUpdate(new JuziAgentBindingService.CreateOrUpdateCommand(
                bindingId,
                request.agentId(),
                request.providerCode(),
                request.modelCode(),
                null,
                request.description()
            ));
            return HttpResponse.ok(ApiResponse.success(toResponse(binding)));
        } catch (AiProviderNotFoundException | AiModelNotFoundException ex) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, ex.getMessage()));
        }
    }

    @Patch("/{bindingId}/status")
    public HttpResponse<ApiResponse<JuziAgentBindingResponse>> updateStatus(
        @PathVariable String bindingId,
        @Body @Valid JuziAgentBindingStatusUpdateRequest request
    ) {
        return bindingService.updateStatus(bindingId, request.status())
            .map(binding -> HttpResponse.ok(ApiResponse.success(toResponse(binding))))
            .orElseGet(() -> HttpResponse.ok(ApiResponse.error(404, "Binding not found")));
    }

    @Delete("/{bindingId}")
    public HttpResponse<ApiResponse<Void>> delete(@PathVariable String bindingId) {
        bindingService.delete(bindingId);
        return HttpResponse.ok(ApiResponse.success(null));
    }
}
