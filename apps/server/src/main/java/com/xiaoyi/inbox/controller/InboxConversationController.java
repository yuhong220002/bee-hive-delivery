package com.xiaoyi.inbox.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.inbox.dto.ChatMessageListResponse;
import com.xiaoyi.inbox.dto.InboxBlacklistRequest;
import com.xiaoyi.inbox.dto.InboxConversationResponse;
import com.xiaoyi.inbox.dto.InboxConversationStateLogResponse;
import com.xiaoyi.inbox.dto.InboxCustomerProfileResponse;
import com.xiaoyi.inbox.dto.InboxPinRequest;
import com.xiaoyi.inbox.dto.InboxSendAttemptResponse;
import com.xiaoyi.inbox.dto.InboxSendMessageRequest;
import com.xiaoyi.inbox.dto.InboxStateReasonRequest;
import com.xiaoyi.inbox.dto.InboxTakeoverRequest;
import com.xiaoyi.inbox.config.InboxAccessGuard;
import com.xiaoyi.inbox.entity.InboxQueueType;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.exception.InboxConversationRebuildInProgressException;
import com.xiaoyi.inbox.service.InboxManualMessageService;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxConversationService.InboxConversationConflictException;
import com.xiaoyi.inbox.service.InboxCustomerProfileService;
import io.micronaut.data.model.Page;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Patch;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

import java.util.List;
import java.util.Optional;

@Controller("/api/v1/inbox/conversations")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class InboxConversationController {
    private final InboxAccessGuard inboxAccessGuard;
    private final InboxConversationService inboxConversationService;
    private final InboxCustomerProfileService inboxCustomerProfileService;
    private final InboxManualMessageService inboxManualMessageService;

    public InboxConversationController(
        InboxAccessGuard inboxAccessGuard,
        InboxConversationService inboxConversationService,
        InboxCustomerProfileService inboxCustomerProfileService,
        InboxManualMessageService inboxManualMessageService
    ) {
        this.inboxAccessGuard = inboxAccessGuard;
        this.inboxConversationService = inboxConversationService;
        this.inboxCustomerProfileService = inboxCustomerProfileService;
        this.inboxManualMessageService = inboxManualMessageService;
    }

    @Get
    public HttpResponse<ApiResponse<Page<InboxConversationResponse>>> list(
        @QueryValue(defaultValue = "0") Integer page,
        @QueryValue(defaultValue = "20") Integer size,
        @QueryValue Optional<InboxQueueType> queueType,
        @QueryValue Optional<InboxServiceMode> serviceMode,
        @QueryValue Optional<Boolean> intentFlagged,
        @QueryValue Optional<Boolean> riskFlagged,
        @QueryValue Optional<String> keyword
    ) {
        if (!inboxAccessGuard.isInboxEnabled()) {
            return inboxDisabledResponse();
        }
        Page<InboxConversationResponse> result = inboxConversationService
            .list(
                page,
                size,
                queueType.orElse(null),
                serviceMode.orElse(null),
                intentFlagged.orElse(null),
                riskFlagged.orElse(null),
                keyword.orElse(null)
            )
            .map(InboxConversationResponse::from);
        return HttpResponse.ok(ApiResponse.success(result));
    }

    @Get("/{conversationKey}")
    public HttpResponse<ApiResponse<InboxConversationResponse>> detail(@PathVariable String conversationKey) {
        if (!inboxAccessGuard.isInboxEnabled()) {
            return inboxDisabledResponse();
        }
        var conversation = inboxConversationService.getByConversationKey(conversationKey);
        if (conversation == null) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, "会话不存在"));
        }
        return HttpResponse.ok(ApiResponse.success(InboxConversationResponse.from(conversation)));
    }

    @Get("/{conversationKey}/messages")
    public HttpResponse<ApiResponse<ChatMessageListResponse>> messages(@PathVariable String conversationKey) {
        if (!inboxAccessGuard.isInboxEnabled()) {
            return inboxDisabledResponse();
        }
        try {
            return HttpResponse.ok(ApiResponse.success(inboxConversationService.listMessages(conversationKey)));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Post("/{conversationKey}/messages")
    public HttpResponse<ApiResponse<InboxSendAttemptResponse>> sendMessage(
        @PathVariable String conversationKey,
        @Header("Idempotency-Key") String idempotencyKey,
        @Body InboxSendMessageRequest request,
        Authentication authentication
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledResponse();
        }
        if (request == null || request.text() == null || request.text().isBlank()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "发送内容不能为空"));
        }
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "Idempotency-Key 不能为空"));
        }
        try {
            var result = inboxManualMessageService.sendText(conversationKey, authentication.getName(), idempotencyKey, request.text());
            return HttpResponse.ok(ApiResponse.success("消息发送成功", result));
        } catch (InboxConversationRebuildInProgressException e) {
            return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, e.getMessage()));
        } catch (InboxConversationConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (InboxManualMessageService.InboxManualMessageSendException e) {
            return HttpResponse.status(HttpStatus.BAD_GATEWAY).body(ApiResponse.error(502, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Get("/{conversationKey}/customer-profile")
    public HttpResponse<ApiResponse<InboxCustomerProfileResponse>> customerProfile(@PathVariable String conversationKey) {
        if (!inboxAccessGuard.isInboxEnabled()) {
            return inboxDisabledResponse();
        }
        var conversation = inboxConversationService.getByConversationKey(conversationKey);
        if (conversation == null) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, "会话不存在"));
        }
        var profile = inboxCustomerProfileService.getByCustomerKey(conversation.getCustomerKey());
        if (profile == null) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, "客户画像不存在"));
        }
        return HttpResponse.ok(ApiResponse.success(InboxCustomerProfileResponse.from(profile)));
    }

    @Get("/{conversationKey}/state-logs")
    public HttpResponse<ApiResponse<List<InboxConversationStateLogResponse>>> stateLogs(@PathVariable String conversationKey) {
        if (!inboxAccessGuard.isInboxEnabled()) {
            return inboxDisabledResponse();
        }
        List<InboxConversationStateLogResponse> result = inboxConversationService.listStateLogs(conversationKey)
            .stream()
            .map(InboxConversationStateLogResponse::from)
            .toList();
        return HttpResponse.ok(ApiResponse.success(result));
    }

    @Patch("/{conversationKey}/read")
    public HttpResponse<ApiResponse<InboxConversationResponse>> markAsRead(
        @PathVariable String conversationKey,
        Authentication authentication
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledResponse();
        }
        try {
            var updated = inboxConversationService.markAsRead(conversationKey, authentication.getName());
            return HttpResponse.ok(ApiResponse.success("未读已清零", InboxConversationResponse.from(updated)));
        } catch (InboxConversationRebuildInProgressException e) {
            return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Patch("/{conversationKey}/takeover")
    public HttpResponse<ApiResponse<InboxConversationResponse>> takeOver(
        @PathVariable String conversationKey,
        @Body InboxTakeoverRequest request,
        Authentication authentication
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledResponse();
        }
        try {
            var updated = inboxConversationService.takeOver(
                conversationKey,
                authentication.getName(),
                request == null ? null : request.getManualTakeoverUntil(),
                request == null ? null : request.getReason()
            );
            return HttpResponse.ok(ApiResponse.success("接管成功", InboxConversationResponse.from(updated)));
        } catch (InboxConversationRebuildInProgressException e) {
            return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, e.getMessage()));
        } catch (InboxConversationConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Patch("/{conversationKey}/release")
    public HttpResponse<ApiResponse<InboxConversationResponse>> release(
        @PathVariable String conversationKey,
        @Body InboxStateReasonRequest request,
        Authentication authentication
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledResponse();
        }
        try {
            var updated = inboxConversationService.release(conversationKey, authentication.getName(), request == null ? null : request.getReason());
            return HttpResponse.ok(ApiResponse.success("释放成功", InboxConversationResponse.from(updated)));
        } catch (InboxConversationRebuildInProgressException e) {
            return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, e.getMessage()));
        } catch (InboxConversationConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Patch("/{conversationKey}/pin")
    public HttpResponse<ApiResponse<InboxConversationResponse>> pin(
        @PathVariable String conversationKey,
        @Body InboxPinRequest request,
        Authentication authentication
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledResponse();
        }
        if (request == null || request.getPinned() == null) {
            return HttpResponse.badRequest(ApiResponse.error(400, "pinned不能为空"));
        }
        try {
            var updated = inboxConversationService.setPinned(conversationKey, request.getPinned(), authentication.getName(), request.getReason());
            return HttpResponse.ok(ApiResponse.success("状态更新成功", InboxConversationResponse.from(updated)));
        } catch (InboxConversationRebuildInProgressException e) {
            return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, e.getMessage()));
        } catch (InboxConversationConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Patch("/{conversationKey}/blacklist")
    public HttpResponse<ApiResponse<InboxConversationResponse>> blacklist(
        @PathVariable String conversationKey,
        @Body InboxBlacklistRequest request,
        Authentication authentication
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledResponse();
        }
        if (request == null || request.getBlacklisted() == null) {
            return HttpResponse.badRequest(ApiResponse.error(400, "blacklisted不能为空"));
        }
        try {
            var updated = inboxConversationService.setBlacklisted(conversationKey, request.getBlacklisted(), authentication.getName(), request.getReason());
            return HttpResponse.ok(ApiResponse.success("状态更新成功", InboxConversationResponse.from(updated)));
        } catch (InboxConversationRebuildInProgressException e) {
            return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, e.getMessage()));
        } catch (InboxConversationConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    @Post("/{conversationKey}/rebuild")
    public HttpResponse<ApiResponse<InboxConversationResponse>> rebuild(
        @PathVariable String conversationKey,
        Authentication authentication
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledResponse();
        }
        try {
            var updated = inboxConversationService.rebuildConversation(conversationKey);
            return HttpResponse.ok(ApiResponse.success("会话重建成功", InboxConversationResponse.from(updated)));
        } catch (InboxConversationRebuildInProgressException e) {
            return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, e.getMessage()));
        } catch (InboxConversationConflictException e) {
            return HttpResponse.status(HttpStatus.CONFLICT).body(ApiResponse.error(409, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return HttpResponse.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(404, e.getMessage()));
        }
    }

    private <T> HttpResponse<ApiResponse<T>> inboxDisabledResponse() {
        return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, "inbox功能已关闭，请稍后重试"));
    }

    private <T> HttpResponse<ApiResponse<T>> inboxWriteDisabledResponse() {
        return HttpResponse.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(503, "inbox写入功能已关闭，请稍后重试"));
    }
}
