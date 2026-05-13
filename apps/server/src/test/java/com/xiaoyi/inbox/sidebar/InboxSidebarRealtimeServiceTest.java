package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.aimodel.service.AiAgentService;
import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.inbox.entity.InboxConversation;
import com.xiaoyi.inbox.entity.InboxServiceMode;
import com.xiaoyi.inbox.service.InboxConversationService;
import com.xiaoyi.inbox.service.InboxCustomerProfileService;
import com.xiaoyi.juzi.repository.JuziWecomAccountBindingRepository;
import com.xiaoyi.juzi.service.JuziAgentBindingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

class InboxSidebarRealtimeServiceTest {
    private InboxCustomerProfileService inboxCustomerProfileService;
    private ChatMessageRepository chatMessageRepository;
    private InboxSidebarRefreshCoordinator refreshCoordinator;
    private InboxSidebarRealtimeService realtimeService;

    @BeforeEach
    void setUp() {
        inboxCustomerProfileService = Mockito.mock(InboxCustomerProfileService.class);
        chatMessageRepository = Mockito.mock(ChatMessageRepository.class);
        refreshCoordinator = Mockito.mock(InboxSidebarRefreshCoordinator.class);
        TenantContextAccessor tenantContextAccessor = Mockito.mock(TenantContextAccessor.class);
        Mockito.when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-1");

        realtimeService = new InboxSidebarRealtimeService(
            Mockito.mock(InboxConversationService.class),
            inboxCustomerProfileService,
            chatMessageRepository,
            new SidebarRefreshEligibilityService(),
            new SidebarRevisionKeyService(),
            refreshCoordinator,
            InboxSidebarObservabilityRecorder.NOOP,
            Mockito.mock(JuziWecomAccountBindingRepository.class),
            Mockito.mock(JuziAgentBindingService.class),
            Mockito.mock(AiAgentService.class),
            tenantContextAccessor
        );
    }

    @Test
    void shouldInvalidateSuggestionsForProjectedOutboundAiMessage() {
        InboxConversation conversation = new InboxConversation();
        conversation.setConversationKey("conv-1");
        conversation.setCustomerKey("customer-1");
        conversation.setServiceMode(InboxServiceMode.MANUAL);
        conversation.setManualTakeoverUntil(1_800_000_000_000L);
        conversation.setAssignedAgentId("agent-1");

        ChatMessage outboundAiMessage = new ChatMessage();
        outboundAiMessage.setId("msg-out-1");
        outboundAiMessage.setConversationKey("conv-1");
        outboundAiMessage.setCustomerKey("customer-1");
        outboundAiMessage.setDirection(ChatMessageDirection.OUTBOUND);
        outboundAiMessage.setSenderRole(ChatSenderRole.AI);
        outboundAiMessage.setMessageType(ChatMessageType.TEXT);
        outboundAiMessage.setTextContent("这里是 AI 回复");

        Mockito.when(inboxCustomerProfileService.getByCustomerKey("customer-1")).thenReturn(null);
        Mockito.when(chatMessageRepository.findTop100ByConversationKeyAndTenantIdOrderByOccurredAtDesc("conv-1", "tenant-1"))
            .thenReturn(List.of(outboundAiMessage));

        realtimeService.onConversationProjected(outboundAiMessage, conversation, false);

        Mockito.verify(refreshCoordinator).onMessageSent(Mockito.argThat(context ->
            "tenant-1".equals(context.tenantId())
                && "conv-1".equals(context.conversationKey())
                && "customer-1".equals(context.customerKey())
                && context.conversation() == conversation
                && context.suggestionRevisionKey() != null
        ));
        Mockito.verify(refreshCoordinator, Mockito.never()).onMeaningfulInboundMessage(Mockito.any(), Mockito.any());
    }
}
