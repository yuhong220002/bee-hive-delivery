package com.xiaoyi.inbox.sidebar;

import com.xiaoyi.chat.entity.ChatMessage;
import com.xiaoyi.chat.entity.ChatMessageDirection;
import com.xiaoyi.chat.entity.ChatMessageType;
import com.xiaoyi.chat.entity.ChatSenderRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InboxSidebarEligibilityServiceTest {
    private SidebarRefreshEligibilityService service;

    @BeforeEach
    void setUp() {
        service = new SidebarRefreshEligibilityService();
    }

    @Test
    void shouldMarkMeaningfulInboundCustomerMessageAsEligibleAfterNormalization() {
        ChatMessage message = buildMessage();
        message.setTextContent("  请问   现在  物流到哪里了  ");

        SidebarRefreshEligibilityService.EligibilityResult result = service.evaluate(message);

        assertTrue(result.eligible());
        assertEquals("请问 现在 物流到哪里了", result.normalizedText());
        assertEquals(null, result.reason());
    }

    @Test
    void shouldSkipWhitelistNoiseAsLowValue() {
        ChatMessage message = buildMessage();
        message.setTextContent(" OK ");

        SidebarRefreshEligibilityService.EligibilityResult result = service.evaluate(message);

        assertFalse(result.eligible());
        assertEquals("OK", result.normalizedText());
        assertEquals("skipped_low_value", result.reason());
    }

    @Test
    void shouldSkipShortNoiseWithoutBusinessKeywords() {
        ChatMessage message = buildMessage();
        message.setTextContent("在吗");

        SidebarRefreshEligibilityService.EligibilityResult result = service.evaluate(message);

        assertFalse(result.eligible());
        assertEquals("skipped_low_value", result.reason());
    }

    @Test
    void shouldKeepShortKeywordMessageEligible() {
        ChatMessage message = buildMessage();
        message.setTextContent("退款");

        SidebarRefreshEligibilityService.EligibilityResult result = service.evaluate(message);

        assertTrue(result.eligible());
        assertEquals("退款", result.normalizedText());
    }

    @Test
    void shouldRejectNonInboundCustomerOrRecalledMessagesBeforeLowValueCheck() {
        ChatMessage outbound = buildMessage();
        outbound.setDirection(ChatMessageDirection.OUTBOUND);
        outbound.setTextContent("退款");

        ChatMessage agent = buildMessage();
        agent.setSenderRole(ChatSenderRole.AGENT);
        agent.setTextContent("退款");

        ChatMessage recalled = buildMessage();
        recalled.setRecalled(true);
        recalled.setTextContent("退款");

        assertEquals("not_inbound", service.evaluate(outbound).reason());
        assertEquals("not_customer", service.evaluate(agent).reason());
        assertEquals("recalled", service.evaluate(recalled).reason());
    }

    @Test
    void shouldRejectBlankNormalizedText() {
        ChatMessage message = buildMessage();
        message.setTextContent("  \n\t  ");

        SidebarRefreshEligibilityService.EligibilityResult result = service.evaluate(message);

        assertFalse(result.eligible());
        assertEquals(null, result.normalizedText());
        assertEquals("blank_text", result.reason());
    }

    private ChatMessage buildMessage() {
        ChatMessage message = new ChatMessage();
        message.setId("msg-1");
        message.setMessageType(ChatMessageType.TEXT);
        message.setDirection(ChatMessageDirection.INBOUND);
        message.setSenderRole(ChatSenderRole.CUSTOMER);
        message.setRecalled(false);
        return message;
    }
}
