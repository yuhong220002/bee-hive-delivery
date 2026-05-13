package com.xiaoyi.inbox.websocket;

import com.xiaoyi.inbox.config.InboxAccessGuard;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.dto.InboxConversationResponse;
import com.xiaoyi.inbox.dto.InboxSendAttemptResponse;
import com.xiaoyi.inbox.exception.InboxConversationRebuildInProgressException;
import com.xiaoyi.inbox.sidebar.InboxSidebarRealtimeService;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxConversationService.InboxConversationConflictException;
import com.xiaoyi.inbox.service.InboxManualMessageService;
import io.micronaut.http.HttpStatus;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@Singleton
@RequiredArgsConstructor
public class InboxMessagesWebSocketCommandDispatcher {
    private static final String INBOX_DISABLED_ERROR_CODE = "INBOX_DISABLED";
    private static final String INBOX_WRITE_DISABLED_ERROR_CODE = "INBOX_WRITE_DISABLED";
    private static final String MANUAL_REFRESH_REASON = "manual_refresh";

    private final InboxConversationService inboxConversationService;
    private final InboxManualMessageService inboxManualMessageService;
    private final TenantContextAccessor tenantContextAccessor;
    private final InboxAccessGuard inboxAccessGuard;
    private final InboxMessagesWebSocketSerializer serializer;
    private final InboxMessagesWebSocketEventPublisher eventPublisher;
    private final InboxSidebarRealtimeService inboxSidebarRealtimeService;

    public InboxMessagesWebSocketProtocol.Ack dispatch(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isInboxEnabled()) {
            return inboxDisabledAck(command.clientCommandId());
        }
        if (containsTenantOverride(command.payload())) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_REQUEST, "TENANT_OVERRIDE_FORBIDDEN", "后续命令禁止覆盖 tenantId");
        }
        return switch (command.type()) {
            case "fetch_conversations" -> dispatchFetchConversations(context, command);
            case "fetch_conversation_detail" -> dispatchFetchConversationDetail(context, command);
            case "fetch_messages" -> dispatchFetchMessages(context, command);
            case "fetch_sidebar_snapshot" -> dispatchFetchSidebarSnapshot(context, command);
            case "mark_read" -> dispatchMarkRead(context, command);
            case "takeover_conversation" -> dispatchTakeover(context, command);
            case "release_conversation" -> dispatchRelease(context, command);
            case "pin_conversation" -> dispatchPin(context, command);
            case "blacklist_conversation" -> dispatchBlacklist(context, command);
            case "send_message" -> dispatchSendMessage(context, command);
            case "refresh_sidebar_insight" -> dispatchRefreshSidebarInsight(context, command);
            case "refresh_sidebar_suggestions" -> dispatchRefreshSidebarSuggestions(context, command);
            case "resume" -> dispatchResume(context, command);
            default -> serializer.error(command.clientCommandId(), HttpStatus.NOT_IMPLEMENTED, "COMMAND_NOT_SUPPORTED", "当前命令暂未接入 WebSocket 传输层");
        };
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchFetchSidebarSnapshot(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        InboxMessagesWebSocketProtocol.ConversationKeyPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.ConversationKeyPayload.class
        );
        var snapshot = tenantContextAccessor.withTenantId(
            context.getTenantId(),
            () -> inboxSidebarRealtimeService.fetchSnapshot(payload.conversationKey())
        );
        if (snapshot == null) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "会话不存在");
        }
        return serializer.success(command.clientCommandId(), "success", snapshot);
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchFetchConversations(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        InboxMessagesWebSocketProtocol.FetchConversationsPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.FetchConversationsPayload.class
        );
        var page = tenantContextAccessor.withTenantId(context.getTenantId(), () -> inboxConversationService
            .list(
                payload.page(),
                payload.size(),
                payload.queueType(),
                payload.serviceMode(),
                payload.intentFlagged(),
                payload.riskFlagged(),
                payload.keyword()
            )
            .map(InboxConversationResponse::from));
        return serializer.success(command.clientCommandId(), "success", page);
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchFetchConversationDetail(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        InboxMessagesWebSocketProtocol.ConversationKeyPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.ConversationKeyPayload.class
        );
        var conversation = tenantContextAccessor.withTenantId(
            context.getTenantId(),
            () -> inboxConversationService.getByConversationKey(payload.conversationKey())
        );
        if (conversation == null) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "会话不存在");
        }
        return serializer.success(command.clientCommandId(), "success", InboxConversationResponse.from(conversation));
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchFetchMessages(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        InboxMessagesWebSocketProtocol.ConversationKeyPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.ConversationKeyPayload.class
        );
        try {
            var result = tenantContextAccessor.withTenantId(
                context.getTenantId(),
                () -> inboxConversationService.listMessages(payload.conversationKey())
            );
            return serializer.success(command.clientCommandId(), "success", result);
        } catch (IllegalArgumentException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", e.getMessage());
        }
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchMarkRead(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledAck(command.clientCommandId());
        }
        InboxMessagesWebSocketProtocol.ConversationKeyPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.ConversationKeyPayload.class
        );
        try {
            var updated = tenantContextAccessor.withTenantId(
                context.getTenantId(),
                () -> inboxConversationService.markAsRead(payload.conversationKey(), context.getOperatorId())
            );
            return serializer.success(command.clientCommandId(), "未读已清零", InboxConversationResponse.from(updated));
        } catch (InboxConversationRebuildInProgressException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.SERVICE_UNAVAILABLE, "CONVERSATION_REBUILDING", e.getMessage());
        } catch (IllegalArgumentException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", e.getMessage());
        } catch (InboxConversationConflictException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.CONFLICT, "CONVERSATION_CONFLICT", e.getMessage());
        }
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchTakeover(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledAck(command.clientCommandId());
        }
        InboxMessagesWebSocketProtocol.TakeoverConversationPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.TakeoverConversationPayload.class
        );
        try {
            var updated = tenantContextAccessor.withTenantId(
                context.getTenantId(),
                () -> inboxConversationService.takeOver(
                    payload.conversationKey(),
                    context.getOperatorId(),
                    payload.manualTakeoverUntil(),
                    payload.reason()
                )
            );
            return serializer.success(command.clientCommandId(), "接管成功", InboxConversationResponse.from(updated));
        } catch (InboxConversationRebuildInProgressException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.SERVICE_UNAVAILABLE, "CONVERSATION_REBUILDING", e.getMessage());
        } catch (IllegalArgumentException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", e.getMessage());
        } catch (InboxConversationConflictException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.CONFLICT, "CONVERSATION_CONFLICT", e.getMessage());
        }
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchRelease(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledAck(command.clientCommandId());
        }
        InboxMessagesWebSocketProtocol.StateReasonPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.StateReasonPayload.class
        );
        try {
            var updated = tenantContextAccessor.withTenantId(
                context.getTenantId(),
                () -> inboxConversationService.release(payload.conversationKey(), context.getOperatorId(), payload.reason())
            );
            return serializer.success(command.clientCommandId(), "释放成功", InboxConversationResponse.from(updated));
        } catch (InboxConversationRebuildInProgressException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.SERVICE_UNAVAILABLE, "CONVERSATION_REBUILDING", e.getMessage());
        } catch (IllegalArgumentException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", e.getMessage());
        } catch (InboxConversationConflictException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.CONFLICT, "CONVERSATION_CONFLICT", e.getMessage());
        }
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchPin(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledAck(command.clientCommandId());
        }
        InboxMessagesWebSocketProtocol.PinConversationPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.PinConversationPayload.class
        );
        if (payload.pinned() == null) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "pinned不能为空");
        }
        try {
            var updated = tenantContextAccessor.withTenantId(
                context.getTenantId(),
                () -> inboxConversationService.setPinned(payload.conversationKey(), payload.pinned(), context.getOperatorId(), payload.reason())
            );
            return serializer.success(command.clientCommandId(), "状态更新成功", InboxConversationResponse.from(updated));
        } catch (InboxConversationRebuildInProgressException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.SERVICE_UNAVAILABLE, "CONVERSATION_REBUILDING", e.getMessage());
        } catch (IllegalArgumentException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", e.getMessage());
        } catch (InboxConversationConflictException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.CONFLICT, "CONVERSATION_CONFLICT", e.getMessage());
        }
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchBlacklist(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledAck(command.clientCommandId());
        }
        InboxMessagesWebSocketProtocol.BlacklistConversationPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.BlacklistConversationPayload.class
        );
        if (payload.blacklisted() == null) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "blacklisted不能为空");
        }
        try {
            var updated = tenantContextAccessor.withTenantId(
                context.getTenantId(),
                () -> inboxConversationService.setBlacklisted(payload.conversationKey(), payload.blacklisted(), context.getOperatorId(), payload.reason())
            );
            return serializer.success(command.clientCommandId(), "状态更新成功", InboxConversationResponse.from(updated));
        } catch (InboxConversationRebuildInProgressException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.SERVICE_UNAVAILABLE, "CONVERSATION_REBUILDING", e.getMessage());
        } catch (IllegalArgumentException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", e.getMessage());
        } catch (InboxConversationConflictException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.CONFLICT, "CONVERSATION_CONFLICT", e.getMessage());
        }
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchSendMessage(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledAck(command.clientCommandId());
        }
        InboxMessagesWebSocketProtocol.SendMessagePayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.SendMessagePayload.class
        );
        if (payload.text() == null || payload.text().isBlank()) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "发送内容不能为空");
        }
        if (payload.idempotencyKey() == null || payload.idempotencyKey().isBlank()) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "Idempotency-Key 不能为空");
        }
        try {
            InboxSendAttemptResponse result = tenantContextAccessor.withTenantId(
                context.getTenantId(),
                () -> inboxManualMessageService.sendText(
                    payload.conversationKey(),
                    context.getOperatorId(),
                    payload.idempotencyKey(),
                    payload.text()
                )
            );
            return serializer.success(command.clientCommandId(), "消息发送成功", result);
        } catch (InboxConversationRebuildInProgressException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.SERVICE_UNAVAILABLE, "CONVERSATION_REBUILDING", e.getMessage());
        } catch (IllegalArgumentException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", e.getMessage());
        } catch (InboxConversationConflictException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.CONFLICT, "CONVERSATION_CONFLICT", e.getMessage());
        } catch (InboxManualMessageService.InboxManualMessageSendException e) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_GATEWAY, e.getErrorCode(), e.getMessage());
        }
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchRefreshSidebarInsight(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledAck(command.clientCommandId());
        }
        InboxMessagesWebSocketProtocol.SidebarRefreshPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.SidebarRefreshPayload.class
        );
        if (!MANUAL_REFRESH_REASON.equals(payload.reason())) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "reason 仅支持 manual_refresh");
        }
        var snapshot = tenantContextAccessor.withTenantId(
            context.getTenantId(),
            () -> inboxSidebarRealtimeService.refreshInsight(payload.conversationKey(), context.getOperatorId())
        );
        if (snapshot == null) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "会话不存在");
        }
        return serializer.success(command.clientCommandId(), "accepted", snapshot);
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchRefreshSidebarSuggestions(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        if (!inboxAccessGuard.isWriteEnabled()) {
            return inboxWriteDisabledAck(command.clientCommandId());
        }
        InboxMessagesWebSocketProtocol.SidebarRefreshPayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.SidebarRefreshPayload.class
        );
        if (!MANUAL_REFRESH_REASON.equals(payload.reason())) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "reason 仅支持 manual_refresh");
        }
        var snapshot = tenantContextAccessor.withTenantId(
            context.getTenantId(),
            () -> inboxSidebarRealtimeService.refreshSuggestions(payload.conversationKey(), context.getOperatorId())
        );
        if (snapshot == null) {
            return serializer.error(command.clientCommandId(), HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "会话不存在");
        }
        return serializer.success(command.clientCommandId(), "accepted", snapshot);
    }

    private InboxMessagesWebSocketProtocol.Ack dispatchResume(
        InboxMessagesWebSocketSessionContext context,
        InboxMessagesWebSocketProtocol.Command command
    ) {
        InboxMessagesWebSocketProtocol.ResumePayload payload = serializer.convertPayload(
            command.payload(),
            InboxMessagesWebSocketProtocol.ResumePayload.class
        );
        if (payload.cursor() == null || payload.cursor().isBlank()) {
            return serializer.error(command.clientCommandId(), HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "cursor 不能为空");
        }

        InboxMessagesWebSocketEventPublisher.ReplayResult replayResult = eventPublisher.replaySince(
            context.getTenantId(),
            payload.cursor(),
            context.getSession()
        );
        if (replayResult.resyncRequired()) {
            return serializer.error(command.clientCommandId(), HttpStatus.CONFLICT, "RESYNC_REQUIRED", "事件游标已过期，请回退快照同步");
        }
        return serializer.success(
            command.clientCommandId(),
            "resume success",
            new InboxMessagesWebSocketProtocol.ResumeAckPayload(payload.cursor(), replayResult.replayedCount())
        );
    }

    private boolean containsTenantOverride(Map<String, Object> payload) {
        return payload != null && payload.get("tenantId") != null;
    }

    private InboxMessagesWebSocketProtocol.Ack inboxDisabledAck(String clientCommandId) {
        return serializer.error(clientCommandId, HttpStatus.SERVICE_UNAVAILABLE, INBOX_DISABLED_ERROR_CODE, "inbox功能已关闭，请稍后重试");
    }

    private InboxMessagesWebSocketProtocol.Ack inboxWriteDisabledAck(String clientCommandId) {
        return serializer.error(clientCommandId, HttpStatus.SERVICE_UNAVAILABLE, INBOX_WRITE_DISABLED_ERROR_CODE, "inbox写入功能已关闭，请稍后重试");
    }
}
