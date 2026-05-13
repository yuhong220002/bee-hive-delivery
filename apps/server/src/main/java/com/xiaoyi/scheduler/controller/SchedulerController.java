package com.xiaoyi.scheduler.controller;

import com.xiaoyi.common.tenant.TenantConstants;
import com.xiaoyi.scheduler.dto.TaskChunkResponse;
import com.xiaoyi.scheduler.dto.TaskConfigCreateRequest;
import com.xiaoyi.scheduler.dto.TaskConfigResponse;
import com.xiaoyi.scheduler.dto.TaskConfigUpdateRequest;
import com.xiaoyi.scheduler.dto.TaskRunResponse;
import com.xiaoyi.scheduler.entity.ScheduledTaskChunk;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.entity.ScheduledTaskRun;
import com.xiaoyi.scheduler.service.DatabaseTaskScheduler;
import com.xiaoyi.scheduler.service.RunControlService;
import com.xiaoyi.scheduler.service.ScheduledTaskConfigService;
import com.xiaoyi.scheduler.service.TaskChunkService;
import com.xiaoyi.scheduler.service.TaskRunService;
import io.micronaut.data.model.Page;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import io.micronaut.validation.Validated;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

@Controller("/api/v1/scheduler")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
@Validated
@RequiredArgsConstructor
public class SchedulerController {

    private final ScheduledTaskConfigService configService;
    private final TaskRunService runService;
    private final TaskChunkService chunkService;
    private final RunControlService runControlService;
    private final DatabaseTaskScheduler scheduler;

    @Get("/tasks")
    public List<TaskConfigResponse> listTasks(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @QueryValue(value = "enabled") Optional<Boolean> enabled
    ) {
        return configService.listByTenant(tenantId, enabled.orElse(null)).stream().map(this::toTaskConfigResponse).toList();
    }

    @Get("/tasks/{taskCode}")
    public HttpResponse<TaskConfigResponse> getTask(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String taskCode
    ) {
        return configService.getByTaskCode(tenantId, taskCode)
            .map(this::toTaskConfigResponse)
            .map(HttpResponse::ok)
            .orElse(HttpResponse.notFound());
    }

    @Post("/tasks")
    public HttpResponse<?> createTask(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @Body @Valid TaskConfigCreateRequest request
    ) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            return HttpResponse.status(HttpStatus.FORBIDDEN);
        }
        try {
            ScheduledTaskConfig config = configService.create(tenantId, request);
            return HttpResponse.created(toTaskConfigResponse(config));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(e.getMessage());
        }
    }

    @Put("/tasks/{taskCode}")
    public HttpResponse<?> updateTask(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String taskCode,
        @Body @Valid TaskConfigUpdateRequest request
    ) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            return HttpResponse.status(HttpStatus.FORBIDDEN);
        }
        try {
            return configService.update(tenantId, taskCode, request)
                .map(this::toTaskConfigResponse)
                .map(HttpResponse::ok)
                .orElse(HttpResponse.notFound());
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(e.getMessage());
        }
    }

    @Post("/tasks/{taskCode}/trigger")
    public HttpResponse<?> triggerTask(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String taskCode
    ) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            return HttpResponse.status(HttpStatus.FORBIDDEN);
        }
        try {
            ScheduledTaskRun run = scheduler.triggerTask(taskCode, tenantId);
            return HttpResponse.ok(toTaskRunResponse(run));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(e.getMessage());
        }
    }

    @Get("/tasks/{taskCode}/runs")
    public Page<TaskRunResponse> listRuns(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String taskCode,
        @QueryValue(value = "page") Integer page,
        @QueryValue(value = "size") Integer size
    ) {
        return runService.listByTaskCode(tenantId, taskCode, page, size).map(this::toTaskRunResponse);
    }

    @Get("/runs/{runId}")
    public HttpResponse<TaskRunResponse> getRun(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String runId
    ) {
        return runService.getById(tenantId, runId)
            .map(this::toTaskRunResponse)
            .map(HttpResponse::ok)
            .orElse(HttpResponse.notFound());
    }

    @Get("/runs/{runId}/chunks")
    public List<TaskChunkResponse> listChunks(
        @Header(TenantConstants.TENANT_HEADER) String tenantId,
        @PathVariable String runId
    ) {
        return chunkService.listByRunId(tenantId, runId).stream().map(this::toTaskChunkResponse).toList();
    }

    @Post("/runs/{runId}/stop")
    public HttpResponse<?> stopRun(@Header(TenantConstants.TENANT_HEADER) String tenantId, @PathVariable String runId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            return HttpResponse.status(HttpStatus.FORBIDDEN);
        }
        return runControlService.stop(tenantId, runId)
            .map(this::toTaskRunResponse)
            .map(HttpResponse::ok)
            .orElse(HttpResponse.notFound());
    }

    @Post("/runs/{runId}/continue")
    public HttpResponse<?> continueRun(@Header(TenantConstants.TENANT_HEADER) String tenantId, @PathVariable String runId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            return HttpResponse.status(HttpStatus.FORBIDDEN);
        }
        return runControlService.continueRun(tenantId, runId)
            .map(this::toTaskRunResponse)
            .map(HttpResponse::ok)
            .orElse(HttpResponse.notFound());
    }

    @Post("/runs/{runId}/rerun-failed")
    public HttpResponse<?> rerunFailed(@Header(TenantConstants.TENANT_HEADER) String tenantId, @PathVariable String runId) {
        if (!TenantConstants.SYSTEM_TENANT_ID.equals(tenantId)) {
            return HttpResponse.status(HttpStatus.FORBIDDEN);
        }
        return runControlService.rerunFailed(tenantId, runId)
            .map(this::toTaskRunResponse)
            .map(HttpResponse::ok)
            .orElse(HttpResponse.notFound());
    }

    private TaskConfigResponse toTaskConfigResponse(ScheduledTaskConfig config) {
        return new TaskConfigResponse(
            config.getId(),
            config.getTaskName(),
            config.getTaskCode(),
            config.getDescription(),
            config.getCronExpression(),
            config.getDefaultParamsJson(),
            config.isEnabled(),
            config.getModuleName(),
            config.getTaskMode().name(),
            config.getChunkStrategy().name(),
            config.getChunkExecutionMode().name(),
            config.getMaxChunkConcurrency(),
            config.isAllowOverlap(),
            config.isAllowManualTrigger(),
            config.getCreatedTime(),
            config.getUpdatedTime()
        );
    }

    private TaskRunResponse toTaskRunResponse(ScheduledTaskRun run) {
        return new TaskRunResponse(
            run.getId(),
            run.getTaskConfigId(),
            run.getTaskCode(),
            run.getTriggerType() == null ? null : run.getTriggerType().name(),
            run.getStatus() == null ? null : run.getStatus().name(),
            run.getTotalChunkCount(),
            run.getPendingChunkCount(),
            run.getRunningChunkCount(),
            run.getSuccessChunkCount(),
            run.getFailedChunkCount(),
            run.getTotalRecordCount(),
            run.getProcessedRecordCount(),
            run.getSuccessRecordCount(),
            run.getFailedRecordCount(),
            run.getSkippedRecordCount(),
            run.getProgressStage(),
            run.getProgressMessage(),
            run.getControlRequested() == null ? null : run.getControlRequested().name(),
            run.getLastErrorMessage(),
            run.getStartedAt(),
            run.getEndedAt(),
            run.getHeartbeatAt(),
            run.getCreatedTime(),
            run.getUpdatedTime()
        );
    }

    private TaskChunkResponse toTaskChunkResponse(ScheduledTaskChunk chunk) {
        return new TaskChunkResponse(
            chunk.getId(),
            chunk.getRunId(),
            chunk.getChunkNo(),
            chunk.getChunkKey(),
            chunk.getStatus() == null ? null : chunk.getStatus().name(),
            chunk.getChunkType(),
            chunk.getParamsJson(),
            chunk.getScheduleStrategy() == null ? null : chunk.getScheduleStrategy().name(),
            chunk.getScheduleParamsJson(),
            chunk.getScheduledAt(),
            chunk.getRecordCount(),
            chunk.getProcessedCount(),
            chunk.getSuccessCount(),
            chunk.getFailedCount(),
            chunk.getSkippedCount(),
            chunk.getRetryCount(),
            chunk.getMaxRetryCount(),
            chunk.getErrorMessage(),
            chunk.getStartedAt(),
            chunk.getEndedAt(),
            chunk.getHeartbeatAt(),
            chunk.getCreatedTime(),
            chunk.getUpdatedTime()
        );
    }
}
