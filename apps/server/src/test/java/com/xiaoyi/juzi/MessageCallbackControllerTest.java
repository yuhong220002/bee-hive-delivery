package com.xiaoyi.juzi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.chat.entity.ChatEvent;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.service.ChatEventService;
import com.xiaoyi.chat.service.ChatKeyResolver;
import com.xiaoyi.chat.service.ChatMessageService;
import com.xiaoyi.chat.service.ChatParticipantService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.service.InboxManualMessageService;
import com.xiaoyi.inbox.service.InboxProjectionService;
import com.xiaoyi.juzi.controller.MessageCallbackController;
import com.xiaoyi.juzi.dto.MessageCallbackResponse;
import com.xiaoyi.juzi.service.AIMessageStorageService;
import com.xiaoyi.juzi.service.JuziBotService;
import com.xiaoyi.juzi.service.JuziContactLookupService;
import com.xiaoyi.juzi.service.JuziCustomerContextService;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import com.xiaoyi.juzi.service.RequestStatusService;
import com.xiaoyi.juzi.spi.JuziReplyGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MessageCallbackControllerTest {
    private ChatKeyResolver chatKeyResolver;
    private ChatEventService chatEventService;
    private ChatMessageService chatMessageService;
    private ChatParticipantService chatParticipantService;
    private InboxProjectionService inboxProjectionService;
    private InboxManualMessageService inboxManualMessageService;
    private JuziBotService juziBotService;
    private AIMessageStorageService aiMessageStorageService;
    private RequestStatusService requestStatusService;
    private JuziReplyGateway juziReplyGateway;
    private JuziWecomAccountBindingService juziWecomAccountBindingService;
    private JuziCustomerContextService juziCustomerContextService;
    private JuziContactLookupService juziContactLookupService;
    private TenantContextAccessor tenantContextAccessor;
    private MessageCallbackController controller;

    @BeforeEach
    void setUp() {
        chatKeyResolver = Mockito.mock(ChatKeyResolver.class);
        chatEventService = Mockito.mock(ChatEventService.class);
        chatMessageService = Mockito.mock(ChatMessageService.class);
        chatParticipantService = Mockito.mock(ChatParticipantService.class);
        inboxProjectionService = Mockito.mock(InboxProjectionService.class);
        inboxManualMessageService = Mockito.mock(InboxManualMessageService.class);
        juziBotService = Mockito.mock(JuziBotService.class);
        aiMessageStorageService = Mockito.mock(AIMessageStorageService.class);
        requestStatusService = Mockito.mock(RequestStatusService.class);
        juziReplyGateway = Mockito.mock(JuziReplyGateway.class);
        juziWecomAccountBindingService = Mockito.mock(JuziWecomAccountBindingService.class);
        juziCustomerContextService = Mockito.mock(JuziCustomerContextService.class);
        juziContactLookupService = Mockito.mock(JuziContactLookupService.class);
        tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);

        when(juziCustomerContextService.buildContext(any(), any(), any())).thenReturn("stub-context");
        when(tenantContextAccessor.withTenantId(eq("tenant-a"), any(java.util.function.Supplier.class)))
            .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        when(juziWecomAccountBindingService.resolveBindingByBotId(any()))
            .thenReturn(Optional.of(new JuziWecomAccountBindingService.BindingTarget(
                "binding-1",
                "tenant-a",
                "bot-1",
                "wxid-1",
                "wecom-1",
                "bot-name-1",
                "token-1",
                null,
                com.xiaoyi.juzi.entity.JuziWecomAccountBinding.AccountStatus.ACTIVE
            )));

        when(chatKeyResolver.resolveConversationKey(any(), any(), any(), any(), any(Boolean.class))).thenReturn("chat-1");
        when(chatKeyResolver.resolveCustomerKey(any(), any(), any(), any(Boolean.class))).thenReturn("customer-1");
        when(chatEventService.storeRawJuziMessageEvent(any())).thenReturn(
            new ChatEventService.StoreResult(ChatEventService.PersistStatus.NEW, newChatEvent("evt-1"))
        );
        when(chatMessageService.storeInboundJuziMessage(any())).thenReturn(
            new ChatMessageService.StoreResult(ChatMessageService.PersistStatus.NEW, newChatMessage("msg-row-1"))
        );

        controller = new MessageCallbackController(
            new ObjectMapper(),
            tenantContextAccessor,
            chatKeyResolver,
            chatEventService,
            chatMessageService,
            chatParticipantService,
            inboxProjectionService,
            inboxManualMessageService,
            juziBotService,
            juziWecomAccountBindingService,
            aiMessageStorageService,
            requestStatusService,
            juziCustomerContextService,
            juziContactLookupService,
            juziReplyGateway
        );
    }

    @Test
    void duplicateMessageReturnsSuccessWithoutFurtherProcessing() {
        when(chatMessageService.storeInboundJuziMessage(any()))
            .thenReturn(new ChatMessageService.StoreResult(ChatMessageService.PersistStatus.DUPLICATE, newChatMessage("msg-row-dup")));

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-1",
                "type": "7",
                "botId": "bot-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "payload": {"text": "hello"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        assertEquals("重复消息已忽略", response.errmsg());
        verify(chatEventService, times(1)).markNormalized("evt-1");
        verify(chatParticipantService, never()).upsertParticipant(any());
        verify(aiMessageStorageService, never()).claimIncomingUserMessage(any(), any(), any(), any());
        verify(requestStatusService, never()).checkAndSetStatus(any(), any(), any(), any());
        verify(juziReplyGateway, never()).generateReply(any());
    }

    @Test
    void statusCheckFailureReturnsSuccessWithoutGatewaySubmit() {
        when(aiMessageStorageService.claimIncomingUserMessage("chat-1", "chat-1", "hello", "msg-status-failed"))
            .thenReturn(AIMessageStorageService.InboundClaimResult.NEW);
        when(requestStatusService.checkAndSetStatus(eq("chat-1"), eq("customer-1"), eq("tenant-a"), eq("msg-status-failed")))
            .thenReturn(RequestStatusService.StatusClaimResult.error());

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-status-failed",
                "type": "7",
                "botId": "bot-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "payload": {"text": "hello"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        verify(chatParticipantService, times(1)).upsertParticipant(any());
        verify(aiMessageStorageService).storeFailedAssistantMessage("chat-1", "chat-1", "请求状态检查失败");
        verify(juziReplyGateway, never()).generateReply(any());
    }

    @Test
    void selfMessageReturnsSuccessWithoutFurtherProcessing() {
        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-self-1",
                "type": "7",
                "botId": "bot-1",
                "token": "token-1",
                "contactId": "contact-1",
                "chatId": "chat-1",
                "isSelf": true,
                "payload": {"text": "hello self"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        assertEquals("机器人自身消息已忽略", response.errmsg());
        verify(chatEventService, times(1)).markNormalized("evt-1");
        verify(chatMessageService, never()).storeInboundJuziMessage(any());
        verify(aiMessageStorageService, never()).claimIncomingUserMessage(any(), any(), any(), any());
        verify(requestStatusService, never()).checkAndSetStatus(any(), any(), any(), any());
        verify(juziReplyGateway, never()).generateReply(any());
    }

    @Test
    void imageMessageStoresImageAndReturnsUnsupportedWhenGatewayMissing() {
        when(aiMessageStorageService.claimIncomingImageMessage(
            "chat-1",
            "chat-1",
            "https://img.example.com/raw.jpg",
            "[用户发送了一张图片]",
            "img-1"
        )).thenReturn(AIMessageStorageService.InboundClaimResult.NEW);
        when(requestStatusService.checkAndSetStatus(eq("chat-1"), eq("customer-1"), eq("tenant-a"), eq("img-1")))
            .thenReturn(RequestStatusService.StatusClaimResult.newRequest("req-1"));
        when(juziReplyGateway.generateReply(any()))
            .thenReturn(JuziReplyGateway.ReplyResult.unsupported("未配置回复网关"));

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "img-1",
                "type": "6",
                "botId": "bot-1",
                "roomId": "room-1",
                "contactName": "王五",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "token": "token-1",
                "payload": {"imageUrl": "https://img.example.com/raw.jpg"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        assertEquals("群聊消息已忽略", response.errmsg());
        verify(chatParticipantService, times(1)).upsertParticipant(any());
        verify(aiMessageStorageService).claimIncomingImageMessage(
            "chat-1",
            "chat-1",
            "https://img.example.com/raw.jpg",
            "[用户发送了一张图片]",
            "img-1"
        );
        verify(juziReplyGateway, never()).generateReply(any());
    }

    @Test
    void missingExternalUserIdShouldBeBackfilledBeforeReply() {
        when(aiMessageStorageService.claimIncomingUserMessage("chat-1", "chat-1", "给我个注册码", "msg-backfill"))
            .thenReturn(AIMessageStorageService.InboundClaimResult.NEW);
        when(requestStatusService.checkAndSetStatus(eq("chat-1"), eq("customer-1"), eq("tenant-a"), eq("msg-backfill")))
            .thenReturn(RequestStatusService.StatusClaimResult.newRequest("req-1"));
        when(juziContactLookupService.resolveExternalUserId("token-1", "chat-1", "contact-1"))
            .thenReturn(Optional.of(new JuziContactLookupService.LookupResult(
                JuziContactLookupService.LookupSource.CHAT_GET,
                "chat-1",
                "contact-1",
                "ext-user-1"
            )));
        ChatParticipant participant = newChatParticipant("participant-1");
        when(chatParticipantService.upsertParticipant(any())).thenReturn(participant);
        ChatMessage outboundMessage = newChatMessage("msg-ai-out-1");
        when(juziReplyGateway.generateReply(any()))
            .thenReturn(JuziReplyGateway.ReplyResult.success(java.util.List.of("ok"), outboundMessage));

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-backfill",
                "type": "7",
                "botId": "bot-1",
                "token": "token-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatId": "chat-1",
                "externalUserId": "",
                "payload": {"text": "给我个注册码"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        ArgumentCaptor<ChatParticipantService.UpsertChatParticipantCommand> participantCaptor =
            ArgumentCaptor.forClass(ChatParticipantService.UpsertChatParticipantCommand.class);
        verify(chatParticipantService).upsertParticipant(participantCaptor.capture());
        assertEquals("ext-user-1", participantCaptor.getValue().externalUserId());

        ArgumentCaptor<JuziReplyGateway.ReplyRequest> replyCaptor = ArgumentCaptor.forClass(JuziReplyGateway.ReplyRequest.class);
        verify(juziReplyGateway).generateReply(replyCaptor.capture());
        assertEquals("req-1", replyCaptor.getValue().requestId());
        assertEquals("customer-1", replyCaptor.getValue().userId());
        assertEquals("ext-user-1", replyCaptor.getValue().externalUserId());
        verify(inboxProjectionService).projectMessage(outboundMessage, participant, "chat-1", "bot-1", false);
    }

    @Test
    void missingExternalUserIdShouldStayNullWhenLookupFails() {
        when(aiMessageStorageService.claimIncomingUserMessage("chat-1", "chat-1", "给我个注册码", "msg-backfill-miss"))
            .thenReturn(AIMessageStorageService.InboundClaimResult.NEW);
        when(requestStatusService.checkAndSetStatus(eq("chat-1"), eq("customer-1"), eq("tenant-a"), eq("msg-backfill-miss")))
            .thenReturn(RequestStatusService.StatusClaimResult.newRequest("req-1"));
        when(juziReplyGateway.generateReply(any()))
            .thenReturn(JuziReplyGateway.ReplyResult.success(java.util.List.of("ok"), newChatMessage("msg-ai-out-2")));

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-backfill-miss",
                "type": "7",
                "botId": "bot-1",
                "token": "token-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatId": "chat-1",
                "externalUserId": "",
                "payload": {"text": "给我个注册码"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        ArgumentCaptor<JuziReplyGateway.ReplyRequest> replyCaptor = ArgumentCaptor.forClass(JuziReplyGateway.ReplyRequest.class);
        verify(juziReplyGateway, times(1)).generateReply(replyCaptor.capture());
        assertNull(replyCaptor.getValue().externalUserId());
    }

    @Test
    void acceptedReplyShouldNotProjectOutboundMessage() {
        when(aiMessageStorageService.claimIncomingUserMessage("chat-1", "chat-1", "稍等", "msg-accepted-1"))
            .thenReturn(AIMessageStorageService.InboundClaimResult.NEW);
        when(requestStatusService.checkAndSetStatus(eq("chat-1"), eq("customer-1"), eq("tenant-a"), eq("msg-accepted-1")))
            .thenReturn(RequestStatusService.StatusClaimResult.newRequest("req-accepted-1"));
        when(juziReplyGateway.generateReply(any()))
            .thenReturn(JuziReplyGateway.ReplyResult.accepted("请求已失效，已跳过发送"));

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-accepted-1",
                "type": "7",
                "botId": "bot-1",
                "token": "token-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "payload": {"text": "稍等"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        verify(inboxProjectionService, times(1)).projectMessage(any(), any(), eq("chat-1"), eq("bot-1"), eq(false));
    }

    @Test
    void groupChatShouldBeShortCircuitedBeforeReply() {
        when(aiMessageStorageService.claimIncomingUserMessage("chat-1", "chat-1", "群里说句话", "msg-group-1"))
            .thenReturn(AIMessageStorageService.InboundClaimResult.NEW);
        when(requestStatusService.checkAndSetStatus(eq("chat-1"), eq("customer-1"), eq("tenant-a"), eq("msg-group-1")))
            .thenReturn(RequestStatusService.StatusClaimResult.newRequest("req-1"));

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-group-1",
                "type": "7",
                "botId": "bot-1",
                "token": "token-1",
                "roomId": "room-1",
                "roomWecomChatId": "room-wecom-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "payload": {"text": "群里说句话"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        assertEquals("群聊消息已忽略", response.errmsg());
        verify(juziReplyGateway, never()).generateReply(any());
    }

    @Test
    void manualTakeoverShouldSkipAiReplyAndCompleteRequestStatus() {
        when(aiMessageStorageService.claimIncomingUserMessage("chat-1", "chat-1", "人工接管一下", "msg-manual-1"))
            .thenReturn(AIMessageStorageService.InboundClaimResult.NEW);
        when(requestStatusService.checkAndSetStatus(eq("chat-1"), eq("customer-1"), eq("tenant-a"), eq("msg-manual-1")))
            .thenReturn(RequestStatusService.StatusClaimResult.newRequest("req-manual-1"));
        when(inboxProjectionService.isManualTakeoverActive(eq("chat-1"), any(Long.class))).thenReturn(true);

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-manual-1",
                "type": "7",
                "botId": "bot-1",
                "token": "token-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "payload": {"text": "人工接管一下"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        assertEquals("人工接管中，已跳过 AI 回复", response.errmsg());
        verify(requestStatusService).complete("chat-1", "tenant-a", "req-manual-1");
        verify(juziCustomerContextService, never()).buildContext(any(), any(), any());
        verify(juziReplyGateway, never()).generateReply(any());
    }

    @Test
    void coworkerMessageShouldBeStoredButSkipAiFlow() {
        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-coworker-1",
                "type": "7",
                "botId": "bot-1",
                "token": "token-1",
                "contactId": "contact-1",
                "contactName": "坐席A",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "coworker": true,
                "payload": {"text": "人工先接一下"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        assertEquals("同事消息已忽略", response.errmsg());
        verify(chatMessageService, times(1)).storeInboundJuziMessage(any());
        verify(aiMessageStorageService, never()).claimIncomingUserMessage(any(), any(), any(), any());
        verify(requestStatusService, never()).checkAndSetStatus(any(), any(), any(), any());
        verify(juziReplyGateway, never()).generateReply(any());
    }

    @Test
    void invalidJsonReturnsSanitizedErrorMessage() {
        MessageCallbackResponse response = controller.messageCallback("{invalid-json");

        assertEquals(1, response.errcode());
        assertEquals("消息处理异常，请稍后重试", response.errmsg());
    }

    @Test
    void callbackReturnsErrorWhenTenantRouteMissing() {
        when(juziWecomAccountBindingService.resolveBindingByBotId(any())).thenReturn(Optional.empty());

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-no-route",
                "type": "7",
                "botId": "bot-1",
                "token": "token-missing-route",
                "contactId": "contact-1",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "payload": {"text": "hello"}
              }
            }
            """);

        assertEquals(1, response.errcode());
        assertEquals("消息处理失败", response.errmsg());
        verify(requestStatusService, never()).checkAndSetStatus(any(), any(), any(), any());
    }

    @Test
    void recallMessageShouldBeStoredAsPlaceholderWithoutEnteringAiFlow() {
        ArgumentCaptor<ChatMessageService.StoreInboundJuziMessageCommand> commandCaptor =
            ArgumentCaptor.forClass(ChatMessageService.StoreInboundJuziMessageCommand.class);

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-recall-1",
                "type": "11",
                "botId": "bot-1",
                "token": "token-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "payload": {"content": "old-msg-id"}
              }
            }
            """);

        assertEquals(0, response.errcode());
        assertEquals("暂不支持的消息类型", response.errmsg());
        verify(chatMessageService).storeInboundJuziMessage(commandCaptor.capture());
        assertEquals("[用户撤回了一条消息]", commandCaptor.getValue().textContent());
        assertEquals("old-msg-id", commandCaptor.getValue().recalledTargetProviderMessageId());
        verify(aiMessageStorageService, never()).claimIncomingUserMessage(any(), any(), any(), any());
        verify(requestStatusService, never()).checkAndSetStatus(any(), any(), any(), any());
    }

    @Test
    void aiFlowExceptionShouldNotRevertNormalizedStatus() {
        when(aiMessageStorageService.claimIncomingUserMessage("chat-1", "chat-1", "hello", "msg-ai-err"))
            .thenReturn(AIMessageStorageService.InboundClaimResult.NEW);
        when(requestStatusService.checkAndSetStatus(eq("chat-1"), eq("customer-1"), eq("tenant-a"), eq("msg-ai-err")))
            .thenThrow(new RuntimeException("simulated AI flow error"));

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-ai-err",
                "type": "7",
                "botId": "bot-1",
                "contactId": "contact-1",
                "contactName": "张三",
                "chatExternalUserId": "customer-1",
                "chatId": "chat-1",
                "payload": {"text": "hello"}
              }
            }
            """);

        assertEquals(1, response.errcode());
        verify(chatEventService, times(1)).markNormalized("evt-1");
        verify(chatEventService, never()).markFailed(any());
    }

    @Test
    void keyResolutionFailureShouldMarkEventFailed() {
        when(chatKeyResolver.resolveCustomerKey(any(), any(), any(), any(Boolean.class))).thenReturn(null);
        when(chatKeyResolver.resolveConversationKey(any(), any(), any(), any(), any(Boolean.class))).thenReturn(null);

        MessageCallbackResponse response = controller.messageCallback("""
            {
              "data": {
                "messageId": "msg-no-key",
                "type": "7",
                "botId": "bot-1",
                "contactId": "contact-1",
                "chatId": "chat-1",
                "payload": {"text": "hello"}
              }
            }
            """);

        assertEquals(1, response.errcode());
        verify(chatEventService, times(1)).markFailed("evt-1");
        verify(chatEventService, never()).markNormalized(any());
    }

    private ChatEvent newChatEvent(String id) {
        ChatEvent chatEvent = new ChatEvent();
        chatEvent.setId(id);
        return chatEvent;
    }

    private ChatMessage newChatMessage(String id) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setId(id);
        return chatMessage;
    }

    private ChatParticipant newChatParticipant(String id) {
        ChatParticipant chatParticipant = new ChatParticipant();
        chatParticipant.setId(id);
        return chatParticipant;
    }
}
