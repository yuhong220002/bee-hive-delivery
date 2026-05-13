package com.xiaoyi.site.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.site.dto.IssueRegistrationInviteCommand;
import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.service.RegistrationInviteService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Patch;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

import java.util.List;
@Controller("/api/admin/v1/invite-codes")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class InviteCodeController {

    private final RegistrationInviteService registrationInviteService;

    public InviteCodeController(RegistrationInviteService registrationInviteService) {
        this.registrationInviteService = registrationInviteService;
    }

    @Post("/generate")
    public HttpResponse<ApiResponse<List<RegistrationInvite>>> generate(Authentication authentication) {
        String createdBy = resolveCreatedBy(authentication);
        String issuerId = authentication == null ? null : authentication.getName();
        RegistrationInvite invite = registrationInviteService.issueInvite(
            new IssueRegistrationInviteCommand(
                "DIRECT",
                "admin-console",
                createdBy,
                "ADMIN",
                issuerId
            )
        );
        return HttpResponse.ok(ApiResponse.success("生成成功", List.of(invite)));
    }

    @Get
    public HttpResponse<ApiResponse<List<RegistrationInvite>>> list() {
        List<RegistrationInvite> codes = registrationInviteService.listAll();
        return HttpResponse.ok(ApiResponse.success("查询成功", codes));
    }

    @Patch("/{id}/disable")
    public HttpResponse<ApiResponse<Void>> disable(String id) {
        try {
            registrationInviteService.revoke(id);
            return HttpResponse.ok(ApiResponse.success("已禁用", null));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }

    private String resolveCreatedBy(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            return "admin";
        }
        return authentication.getName();
    }
}
