package com.xiaoyi.juzi.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.dto.JuziBotConfigRequest;
import com.xiaoyi.juzi.dto.JuziBotListResponse;
import com.xiaoyi.juzi.dto.JuziBotResponse;
import com.xiaoyi.juzi.entity.JuziBot;
import com.xiaoyi.juzi.exception.JuziBotNotFoundException;
import com.xiaoyi.juzi.service.JuziBotService;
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
import io.micronaut.serde.annotation.Serdeable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Controller("/api/admin/v1/juzi-bots")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
@Slf4j
public class JuziBotController {
    private final JuziBotService juziBotService;
    private final TenantContextAccessor tenantContextAccessor;

    @Get
    public HttpResponse<ApiResponse<JuziBotListResponse>> list() {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        List<JuziBotResponse> bots = juziBotService.getAllBots(tenantId).stream()
            .map(JuziBotResponse::from)
            .toList();
        return HttpResponse.ok(ApiResponse.success(new JuziBotListResponse(bots, bots.size())));
    }

    @Get("/{id}")
    public HttpResponse<ApiResponse<JuziBotResponse>> detail(@PathVariable String id) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return juziBotService.getAllBots(tenantId).stream()
            .filter(bot -> bot.getId().equals(id))
            .findFirst()
            .map(bot -> HttpResponse.ok(ApiResponse.success(JuziBotResponse.from(bot))))
            .orElseGet(() -> {
                log.warn("句子机器人详情查询失败 tenantId={} botId={} 原因=机器人不存在", tenantId, id);
                return HttpResponse.ok(ApiResponse.error(404, "机器人不存在"));
            });
    }

    @Put("/{id}/config")
    public HttpResponse<ApiResponse<JuziBotResponse>> configure(@PathVariable String id, @Body JuziBotConfigRequest request) {
        try {
            JuziBot bot = juziBotService.configureBot(
                id,
                request == null ? null : request.userId(),
                request == null ? null : request.userName(),
                request == null ? null : request.botName(),
                request == null ? null : request.remark()
            );
            return HttpResponse.ok(ApiResponse.success(JuziBotResponse.from(bot)));
        } catch (JuziBotNotFoundException e) {
            log.warn("句子机器人配置失败 botId={} 原因={}", id, e.getMessage());
            return HttpResponse.ok(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Put("/{id}/set-default")
    public HttpResponse<ApiResponse<Void>> setDefault(@PathVariable String id) {
        juziBotService.setDefaultBot(id, tenantContextAccessor.getRequiredTenantId());
        return HttpResponse.ok(ApiResponse.success(null));
    }

    @Put("/{id}/status")
    public HttpResponse<ApiResponse<Void>> updateStatus(@PathVariable String id, @Body BotStatusUpdateRequest request) {
        try {
            juziBotService.updateBotStatus(id, request == null ? null : request.status());
            return HttpResponse.ok(ApiResponse.success(null));
        } catch (JuziBotNotFoundException e) {
            log.warn("句子机器人状态更新失败 botId={} 原因={}", id, e.getMessage());
            return HttpResponse.ok(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Get("/available")
    public HttpResponse<ApiResponse<List<JuziBotResponse>>> available() {
        List<JuziBotResponse> bots = juziBotService.getAvailableBots(tenantContextAccessor.getRequiredTenantId())
            .stream()
            .map(JuziBotResponse::from)
            .toList();
        return HttpResponse.ok(ApiResponse.success(bots));
    }

    @Get("/default")
    public HttpResponse<ApiResponse<JuziBotResponse>> defaultBot() {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return juziBotService.getDefaultBot(tenantContextAccessor.getRequiredTenantId())
            .map(bot -> HttpResponse.ok(ApiResponse.success(JuziBotResponse.from(bot))))
            .orElseGet(() -> {
                log.warn("句子默认机器人查询失败 tenantId={} 原因=默认机器人不存在", tenantId);
                return HttpResponse.ok(ApiResponse.error(404, "默认机器人不存在"));
            });
    }

    @Delete("/{id}")
    public HttpResponse<ApiResponse<Void>> delete(@PathVariable String id) {
        juziBotService.deleteBot(id);
        return HttpResponse.ok(ApiResponse.success(null));
    }

    @Serdeable
    public record BotStatusUpdateRequest(JuziBot.BotStatus status) {
    }
}
