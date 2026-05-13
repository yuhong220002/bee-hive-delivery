package com.xiaoyi.juzi.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.chat.entity.ChatEventCategory;
import com.xiaoyi.chat.service.ChatEventService;
import com.xiaoyi.chat.service.ChatKeyResolver;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.chat.service.ChatParticipantService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.service.InboxManualMessageService;
import com.xiaoyi.inbox.service.InboxProjectionService;
import com.xiaoyi.juzi.dto.MessageCallbackResponse;
import com.xiaoyi.juzi.enums.JuziMessageType;
import com.xiaoyi.juzi.service.AIMessageStorageService;
import com.xiaoyi.juzi.service.JuziContactLookupService;
import com.xiaoyi.juzi.service.JuziBotService;
import com.xiaoyi.juzi.service.JuziCustomerContextService;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import com.xiaoyi.juzi.service.RequestStatusService;
import com.xiaoyi.juzi.spi.JuziReplyGateway;

import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
@Controller("/chatly/callback")
@Secured(SecurityRule.IS_ANONYMOUS)
@ExecuteOn(TaskExecutors.BLOCKING)
@RequiredArgsConstructor
public class MessageCallbackController {
    private final ObjectMapper objectMapper;
    private final TenantContextAccessor tenantContextAccessor;
    private final ChatKeyResolver chatKeyResolver;
    private final ChatEventService chatEventService;
    private final ChatMessageService chatMessageService;
    private final ChatParticipantService chatParticipantService;
    private final InboxProjectionService inboxProjectionService;
    private final InboxManualMessageService inboxManualMessageService;
    private final JuziBotService juziBotService;
    private final JuziWecomAccountBindingService juziWecomAccountBindingService;
    private final AIMessageStorageService aiMessageStorageService;
    private final RequestStatusService requestStatusService;
    private final JuziCustomerContextService juziCustomerContextService;
    private final JuziContactLookupService juziContactLookupService;

    private final JuziReplyGateway juziReplyGateway;

    @Post("/message")
    public MessageCallbackResponse messageCallback(@Body String rawJson) {
        try {
            log.info(
                "juzi callback received bodyLength={} rawJson={}",
                rawJson == null ? 0 : rawJson.length(),
                rawJson
            );
            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode data = root.path("data");
            if (data.isMissingNode() || data.isNull()) {
                log.warn("juzi callback invalid payload: missing data node");
                return MessageCallbackResponse.error("消息格式不合法");
            }
            MessageContext context = parseContext(rawJson, data);
            if (context == null) {
                log.warn("juzi callback invalid payload: required fields missing");
                return MessageCallbackResponse.error("消息格式不合法");
            }
            log.info(
                "juzi callback parsed full messageId={} type={} chatId={} contactId={} roomId={} roomWecomChatId={} botId={} token={} contactName={} avatar={} contactType={} source={} occurredAt={} isSelf={} coworker={} groupChat={} customerExternalUserId={} externalUserId={} content={} imageUrl={} recalledTargetProviderMessageId={} payloadJson={} rawJson={}",
                context.messageId(),
                context.messageType().getCode(),
                context.chatId(),
                context.imContactId(),
                context.imRoomId(),
                context.roomWecomChatId(),
                context.imBotId(),
                context.token(),
                context.contactName(),
                context.avatar(),
                context.contactType(),
                context.sourceCode(),
                context.occurredAt(),
                context.isSelf(),
                context.coworker(),
                context.groupChat(),
                context.customerExternalUserId(),
                context.externalUserId(),
                context.content(),
                context.imageUrl(),
                context.recalledTargetProviderMessageId(),
                context.payloadJson(),
                context.rawJson()
            );
            JuziWecomAccountBindingService.BindingTarget bindingTarget = juziWecomAccountBindingService
                .resolveBindingByBotId(context.imBotId())
                .orElse(null);
            String targetTenantId = bindingTarget == null ? null : bindingTarget.tenantId();
            if (targetTenantId == null || targetTenantId.isBlank()) {
                log.warn(
                    "juzi callback route resolve failed messageId={} botId={} tokenPresent={}",
                    context.messageId(),
                    context.imBotId(),
                    context.token() != null
                );
                return MessageCallbackResponse.error("消息处理失败");
            }
            return tenantContextAccessor.withTenantId(targetTenantId, () -> handleParsedContext(context, bindingTarget));
        } catch (Exception e) {
            log.error("juzi callback process error error={}", e.toString());
            return MessageCallbackResponse.error("消息处理异常，请稍后重试");
        }
    }

    @Post("/message-result")
    public MessageCallbackResponse messageResultCallback(@Body String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode payload = root.path("data");
            if (payload.isMissingNode() || payload.isNull()) {
                payload = root;
            }

            String imBotId = textOf(payload, "imBotId", "imBotId\t");
            String token = textOf(payload, "token");
            JuziWecomAccountBindingService.BindingTarget bindingTarget = resolveBindingTarget(imBotId, token);
            if (bindingTarget == null) {
                log.warn("juzi message result callback ignored reason=binding-missing rawJson={}", rawJson);
                return MessageCallbackResponse.success("未找到绑定，已忽略");
            }

            String tenantId = bindingTarget.tenantId();
            String providerRequestId = textOf(payload, "requestId");
            String providerMessageId = textOf(payload, "messageId");
            Long timestamp = longOf(payload, "timestamp");
            boolean success = isSuccessCallback(payload);
            String failureCode = firstNonBlank(textOf(payload, "sendCode", "sendCode\t"), textOf(payload, "errcode"));
            String failureMessage = textOf(payload, "errmsg", "message");

            return tenantContextAccessor.withTenantId(tenantId, () -> {
                inboxManualMessageService.handleSendResult(
                    tenantId,
                    providerRequestId,
                    providerMessageId,
                    success,
                    failureCode,
                    failureMessage,
                    timestamp
                );
                return MessageCallbackResponse.success();
            });
        } catch (Exception e) {
            log.error("juzi message result callback error error={}", e.toString());
            return MessageCallbackResponse.error("发送结果回调处理异常，请稍后重试");
        }
    }

    private MessageCallbackResponse handleParsedContext(MessageContext context, JuziWecomAccountBindingService.BindingTarget bindingTarget) {
        String tenantId = bindingTarget.tenantId();
        String chatEventId = null;
        boolean normalized = false;
        try {
            log.info(
                "juzi callback parsed tenantId={} messageId={} type={} chatId={} contactId={} roomId={} botId={} occurredAt={}",
                tenantId,
                context.messageId(),
                context.messageType().getCode(),
                context.chatId(),
                context.imContactId(),
                context.roomId(),
                context.imBotId(),
                context.occurredAt()
            );

            ChatEventService.StoreResult eventStoreResult = chatEventService.storeRawJuziMessageEvent(
                new ChatEventService.StoreRawJuziEventCommand(
                    context.messageId(),
                    ChatEventCategory.MESSAGE,
                    context.messageType().getCode(),
                    context.chatId(),
                    context.imBotId(),
                    context.imContactId(),
                    context.externalUserId(),
                    context.customerExternalUserId(),
                    context.imRoomId(),
                    context.roomWecomChatId(),
                    context.occurredAt(),
                    System.currentTimeMillis(),
                    context.rawJson(),
                    context.messageId()
                )
            );
            if (eventStoreResult.status() == ChatEventService.PersistStatus.DUPLICATE) {
                return MessageCallbackResponse.success("重复消息已忽略");
            }
            chatEventId = eventStoreResult.chatEvent().getId();

            if (context.isSelf()) {
                log.info(
                    "juzi callback ignored self message tenantId={} messageId={} chatId={} botId={}",
                    tenantId,
                    context.messageId(),
                    context.chatId(),
                    context.imBotId()
                );
                chatEventService.markNormalized(chatEventId);
                normalized = true;
                return MessageCallbackResponse.success("机器人自身消息已忽略");
            }

            String customerKey = chatKeyResolver.resolveCustomerKey(
                context.customerExternalUserId(),
                context.externalUserId(),
                context.imContactId(),
                context.coworker()
            );
            String resolvedExternalUserId = resolveExternalUserId(context, bindingTarget.tokenValue());
            String conversationKey = chatKeyResolver.resolveConversationKey(
                context.chatId(),
                context.imContactId(),
                context.imRoomId(),
                context.roomWecomChatId(),
                context.groupChat()
            );
            if (customerKey == null || conversationKey == null) {
                log.warn(
                    "juzi callback key resolution failed messageId={} coworker={} groupChat={} customerKeyPresent={} conversationKeyPresent={} chatExternalUserIdPresent={} externalUserIdPresent={} contactIdPresent={} chatIdPresent={} roomIdPresent={} roomWecomChatIdPresent={}",
                    context.messageId(),
                    context.coworker(),
                    context.groupChat(),
                    customerKey != null,
                    conversationKey != null,
                    context.customerExternalUserId() != null,
                    context.externalUserId() != null,
                    context.imContactId() != null,
                    context.chatId() != null,
                    context.imRoomId() != null,
                    context.roomWecomChatId() != null
                );
                chatEventService.markFailed(chatEventId);
                return MessageCallbackResponse.error("缺少会话关键字段");
            }

            ChatMessageService.StoreResult chatMessageResult = chatMessageService.storeInboundJuziMessage(
                new ChatMessageService.StoreInboundJuziMessageCommand(
                    context.messageId(),
                    conversationKey,
                    customerKey,
                    context.contactName(),
                    context.messageType(),
                    buildDisplayContent(context),
                    context.payloadJson(),
                    buildMediaJson(context),
                    context.sourceCode(),
                    resolveOccurredAt(context),
                    chatEventId,
                    context.coworker(),
                    context.recalledTargetProviderMessageId()
                )
            );
            if (chatMessageResult.status() == ChatMessageService.PersistStatus.DUPLICATE) {
                chatEventService.markNormalized(chatEventId);
                normalized = true;
                return MessageCallbackResponse.success("重复消息已忽略");
            }

            var participant = chatParticipantService.upsertParticipant(
                new ChatParticipantService.UpsertChatParticipantCommand(
                    customerKey,
                    resolvedExternalUserId,
                    context.customerExternalUserId(),
                    context.imContactId(),
                    context.contactName(),
                    context.avatar(),
                    context.contactType(),
                    context.coworker(),
                    resolveOccurredAt(context)
                )
            );
            inboxProjectionService.projectMessage(
                chatMessageResult.chatMessage(),
                participant,
                context.chatId(),
                context.imBotId(),
                context.groupChat()
            );
            chatEventService.markNormalized(chatEventId);
            normalized = true;

            if (!context.messageType().isSupported()) {
                return MessageCallbackResponse.success("暂不支持的消息类型");
            }

            if (context.coworker()) {
                log.info(
                    "juzi coworker message reply skipped tenantId={} messageId={} conversationKey={} customerKey={}",
                    tenantId,
                    context.messageId(),
                    conversationKey,
                    customerKey
                );
                return MessageCallbackResponse.success("同事消息已忽略");
            }

            ClaimedIncomingMessage claimedMessage = claimIncomingMessage(context, conversationKey);
            if (claimedMessage.claimResult() == AIMessageStorageService.InboundClaimResult.DUPLICATE) {
                return MessageCallbackResponse.success("重复消息已忽略");
            }

            if (context.imBotId() != null && !context.imBotId().isBlank()) {
                juziBotService.autoDetectOrCreateBotWithToken(
                    context.imBotId(),
                    null,
                    resolveBotName(context)
                );
            }

            RequestStatusService.StatusClaimResult statusResult = requestStatusService.checkAndSetStatus(
                conversationKey,
                customerKey,
                tenantId,
                context.messageId()
            );
            if (statusResult.status() == RequestStatusService.ClaimStatus.ERROR
                || statusResult.requestId() == null
                || statusResult.requestId().isBlank()) {
                aiMessageStorageService.storeFailedAssistantMessage(conversationKey, conversationKey, "请求状态检查失败");
                return MessageCallbackResponse.success();
            }

            if (context.groupChat()) {
                log.info(
                    "juzi group chat reply skipped tenantId={} messageId={} conversationKey={} roomId={} roomWecomChatId={}",
                    tenantId,
                    context.messageId(),
                    conversationKey,
                    context.imRoomId(),
                    context.roomWecomChatId()
                );
                return MessageCallbackResponse.success("群聊消息已忽略");
            }

            if (inboxProjectionService.isManualTakeoverActive(conversationKey, System.currentTimeMillis())) {
                log.info(
                    "juzi manual takeover reply skipped tenantId={} messageId={} conversationKey={} customerKey={}",
                    tenantId,
                    context.messageId(),
                    conversationKey,
                    customerKey
                );
                requestStatusService.complete(conversationKey, tenantId, statusResult.requestId());
                return MessageCallbackResponse.success("人工接管中，已跳过 AI 回复");
            }

            String businessContext = juziCustomerContextService.buildContext(tenantId, customerKey, conversationKey);

            JuziReplyGateway.ReplyResult replyResult = juziReplyGateway.generateReply(
                new JuziReplyGateway.ReplyRequest(
                    tenantId,
                    conversationKey,
                    statusResult.requestId(),
                    context.messageId(),
                    customerKey,
                    resolvedExternalUserId,
                    context.imBotId(),
                    context.imContactId(),
                    context.roomId(),
                    bindingTarget.tokenValue(),
                    claimedMessage.userContent(),
                    context.messageType(),
                    context.groupChat(),
                    context.imageUrl(),
                    businessContext,
                    null  // responseSchema not used in internal AI mode
                )
            );

            if (replyResult.status() == JuziReplyGateway.Status.UNSUPPORTED) {
                aiMessageStorageService.storeFailedAssistantMessage(conversationKey, conversationKey, replyResult.message());
                return MessageCallbackResponse.success(replyResult.message());
            }
            if (replyResult.status() == JuziReplyGateway.Status.FAILURE) {
                aiMessageStorageService.storeFailedAssistantMessage(conversationKey, conversationKey, replyResult.message());
                return MessageCallbackResponse.success();
            }
            if (replyResult.status() == JuziReplyGateway.Status.ACCEPTED) {
                return MessageCallbackResponse.success();
            }

            if (replyResult.chatMessage() != null) {
                inboxProjectionService.projectMessage(
                    replyResult.chatMessage(),
                    participant,
                    context.chatId(),
                    context.imBotId(),
                    context.groupChat()
                );
            }

            return MessageCallbackResponse.success("消息处理成功");
        } catch (Exception e) {
            if (chatEventId != null && !normalized) {
                chatEventService.markFailed(chatEventId);
            }
            log.error("juzi callback process error error={}", e.toString());
            return MessageCallbackResponse.error("消息处理异常，请稍后重试");
        }
    }

    private JuziWecomAccountBindingService.BindingTarget resolveBindingTarget(String imBotId, String token) {
        if (imBotId != null && !imBotId.isBlank()) {
            return juziWecomAccountBindingService.resolveBindingByBotId(imBotId).orElse(null);
        }
        if (token != null && !token.isBlank()) {
            return juziWecomAccountBindingService.resolveBindingByTokenValue(token).orElse(null);
        }
        return null;
    }

    private boolean isSuccessCallback(JsonNode payload) {
        JsonNode sentStatus = fieldOf(payload, "sentStatus");
        if (sentStatus != null && !sentStatus.isNull()) {
            return sentStatus.asBoolean(false);
        }
        String sendCode = textOf(payload, "sendCode", "sendCode\t", "errcode");
        return sendCode == null || sendCode.isBlank() || "0".equals(sendCode);
    }

    private JsonNode fieldOf(JsonNode node, String... fieldNames) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        for (String fieldName : fieldNames) {
            JsonNode value = node.get(fieldName);
            if (value != null && !value.isNull() && !value.isMissingNode()) {
                return value;
            }
        }
        return null;
    }

    private String textOf(JsonNode node, String... fieldNames) {
        JsonNode value = fieldOf(node, fieldNames);
        if (value == null) {
            return null;
        }
        String text = value.asText(null);
        return text == null || text.isBlank() ? null : text.trim();
    }

    private Long longOf(JsonNode node, String... fieldNames) {
        JsonNode value = fieldOf(node, fieldNames);
        if (value == null) {
            return null;
        }
        return value.isNumber() ? value.asLong() : value.asLong(0L);
    }

    private ClaimedIncomingMessage claimIncomingMessage(MessageContext context, String conversationKey) {
        if (context.messageType() == JuziMessageType.IMAGE) {
            String placeholder = "[用户发送了一张图片]";
            AIMessageStorageService.InboundClaimResult claimResult = aiMessageStorageService.claimIncomingImageMessage(
                conversationKey,
                conversationKey,
                context.imageUrl(),
                placeholder,
                context.messageId()
            );
            return new ClaimedIncomingMessage(claimResult, placeholder);
        }

        String content = context.content();
        AIMessageStorageService.InboundClaimResult claimResult = aiMessageStorageService.claimIncomingUserMessage(
            conversationKey,
            conversationKey,
            content,
            context.messageId()
        );
        return new ClaimedIncomingMessage(claimResult, content);
    }

    private MessageContext parseContext(String rawJson, JsonNode data) {
        String messageId = text(data, "messageId");
        String messageTypeCode = text(data, "type");
        String imBotId = text(data, "botId");
        JsonNode payload = data.path("payload");
        if (messageId == null || messageTypeCode == null || payload.isMissingNode() || payload.isNull()) {
            return null;
        }
        JuziMessageType messageType = JuziMessageType.fromCode(messageTypeCode);
        String roomId = text(data, "roomId");
        String roomWecomChatId = text(data, "roomWecomChatId");
        String chatId = text(data, "chatId");
        boolean groupChat = firstNonBlank(roomId, roomWecomChatId) != null;
        String content = extractContent(messageType, payload);
        String imageUrl = messageType == JuziMessageType.IMAGE ? text(payload, "imageUrl") : null;
        String recalledTargetProviderMessageId = extractRecalledTargetProviderMessageId(messageType, payload);
        return new MessageContext(
            rawJson,
            messageId,
            messageType,
            imBotId,
            text(data, "contactId"),
            roomId,
            roomWecomChatId,
            text(data, "chatExternalUserId"),
            text(data, "externalUserId"),
            chatId,
            text(data, "token"),
            text(data, "contactName"),
            text(data, "avatar"),
            text(data, "contactType"),
            text(data, "source"),
            longValue(data, "timestamp"),
            booleanValue(data, "isSelf"),
            booleanValue(data, "coworker"),
            groupChat,
            content,
            imageUrl,
            recalledTargetProviderMessageId,
            payload.toString()
        );
    }

    private String extractContent(JuziMessageType messageType, JsonNode payload) {
        if (messageType == JuziMessageType.TEXT) {
            return firstNonBlank(text(payload, "text"), text(payload, "pureText"));
        }
        if (messageType == JuziMessageType.VOICE) {
            return firstNonBlank(text(payload, "text"), "[语音消息]");
        }
        if (messageType == JuziMessageType.IMAGE) {
            return "[用户发送了一张图片]";
        }
        if (messageType == JuziMessageType.RECALL) {
            return "[用户撤回了一条消息]";
        }
        if (messageType == JuziMessageType.SYSTEM || messageType == JuziMessageType.WECHAT_SYSTEM || messageType == JuziMessageType.APP) {
            return "[系统消息]";
        }
        return null;
    }

    private String resolveBotName(MessageContext context) {
        if (context.imBotId() == null || context.imBotId().isBlank()) {
            return "自动检测机器人";
        }
        return "机器人-" + context.imBotId().substring(0, Math.min(8, context.imBotId().length()));
    }

    private String buildDisplayContent(MessageContext context) {
        if (context.content() != null && !context.content().isBlank()) {
            return context.content();
        }
        return switch (context.messageType()) {
            case IMAGE -> "[用户发送了一张图片]";
            case RECALL -> "[用户撤回了一条消息]";
            case SYSTEM, WECHAT_SYSTEM, APP, GROUP_INVITE -> "[系统消息]";
            case VIDEO, VIDEO_FEED -> "[用户发送了一段视频]";
            case LINK, WEAPP -> "[用户发送了一条链接消息]";
            case VOICE -> "[语音消息]";
            default -> "[暂不支持的消息类型]";
        };
    }

    private String buildMediaJson(MessageContext context) {
        if (context.payloadJson() == null || context.payloadJson().isBlank()) {
            return null;
        }
        return switch (context.messageType()) {
            case IMAGE, VOICE, VIDEO, VIDEO_FEED, LINK, WEAPP -> context.payloadJson();
            default -> null;
        };
    }

    private Long resolveOccurredAt(MessageContext context) {
        return context.occurredAt() == null ? System.currentTimeMillis() : context.occurredAt();
    }

    private String resolveExternalUserId(MessageContext context, String tokenValue) {
        if (context.externalUserId() != null && !context.externalUserId().isBlank()) {
            return context.externalUserId();
        }
        if (context.groupChat()) {
            return null;
        }
        if (tokenValue == null || tokenValue.isBlank()) {
            return null;
        }
        return juziContactLookupService.resolveExternalUserId(
            tokenValue,
            context.chatId(),
            context.imContactId()
        ).map(result -> {
            log.info(
                "juzi external user id resolved source={} chatId={} contactId={} externalUserId={}",
                result.source(),
                result.chatId(),
                result.contactId(),
                result.externalUserId()
            );
            return result.externalUserId();
        }).orElse(null);
    }

    private String extractRecalledTargetProviderMessageId(JuziMessageType messageType, JsonNode payload) {
        if (messageType != JuziMessageType.RECALL) {
            return null;
        }
        return firstNonBlank(
            text(payload, "targetMsgId"),
            text(payload, "targetMessageId"),
            text(payload, "msgId"),
            text(payload, "messageId"),
            text(payload, "content")
        );
    }

    private String text(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || node.path(field).isMissingNode() || node.path(field).isNull()) {
            return null;
        }
        String value = node.path(field).asText();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Long longValue(JsonNode node, String field) {
        String value = text(node, field);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean booleanValue(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || node.path(field).isMissingNode() || node.path(field).isNull()) {
            return false;
        }
        return node.path(field).asBoolean(false);
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private record MessageContext(
        String rawJson,
        String messageId,
        JuziMessageType messageType,
        String imBotId,
        String imContactId,
        String imRoomId,
        String roomWecomChatId,
        String customerExternalUserId,
        String externalUserId,
        String chatId,
        String token,
        String contactName,
        String avatar,
        String contactType,
        String sourceCode,
        Long occurredAt,
        boolean isSelf,
        boolean coworker,
        boolean groupChat,
        String content,
        String imageUrl,
        String recalledTargetProviderMessageId,
        String payloadJson
    ) {
        String roomId() {
            return imRoomId != null ? imRoomId : roomWecomChatId;
        }
    }

    private record ClaimedIncomingMessage(AIMessageStorageService.InboundClaimResult claimResult, String userContent) {
    }
}
