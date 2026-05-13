package com.xiaoyi.site.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.site.dto.PartnerApplyRequest;
import com.xiaoyi.site.service.PartnerApplicationService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

@Controller("/api/auth/partner")
@Secured(SecurityRule.IS_ANONYMOUS)
@ExecuteOn(TaskExecutors.BLOCKING)
public class PartnerApplicationController {

    private final PartnerApplicationService partnerApplicationService;

    public PartnerApplicationController(PartnerApplicationService partnerApplicationService) {
        this.partnerApplicationService = partnerApplicationService;
    }

    @Post("/apply")
    public HttpResponse<ApiResponse<Void>> apply(@Body PartnerApplyRequest request) {
        try {
            partnerApplicationService.submit(
                request.company(),
                request.contact(),
                request.phone(),
                request.resource()
            );
            return HttpResponse.ok(ApiResponse.success("申请已提交", null));
        } catch (IllegalArgumentException e) {
            return HttpResponse.badRequest(ApiResponse.error(400, e.getMessage()));
        }
    }
}
