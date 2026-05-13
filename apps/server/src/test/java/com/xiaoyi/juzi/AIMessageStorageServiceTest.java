package com.xiaoyi.juzi;

import com.xiaoyi.common.tenant.DefaultTenantContextAccessor;
import com.xiaoyi.juzi.entity.AIMessage;
import com.xiaoyi.juzi.repository.AIMessageRepository;
import com.xiaoyi.juzi.service.AIMessageStorageService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

class AIMessageStorageServiceTest {
    private AIMessageRepository repository;
    private AIMessageStorageService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(AIMessageRepository.class);
        service = new AIMessageStorageService(repository, new DefaultTenantContextAccessor());
    }

    @Test
    void claimIncomingUserMessageReturnsNewWhenSaveSuccess() {
        AIMessageStorageService.InboundClaimResult result = service.claimIncomingUserMessage(
            "conv-1",
            "session-1",
            "hello",
            "msg-1"
        );

        assertEquals(AIMessageStorageService.InboundClaimResult.NEW, result);
    }

    @Test
    void claimIncomingUserMessageReturnsDuplicateWhenUniqueConstraintConflict() {
        doThrow(new RuntimeException(
            "insert failed",
            new ConstraintViolationException("uniq_ai_message_tenant_external_message", Set.of())
        )).when(repository).save(any());

        AIMessageStorageService.InboundClaimResult result = service.claimIncomingUserMessage(
            "conv-1",
            "session-1",
            "hello",
            "msg-1"
        );

        assertEquals(AIMessageStorageService.InboundClaimResult.DUPLICATE, result);
    }

    @Test
    void claimIncomingUserMessageThrowsWhenNonDuplicateDatabaseError() {
        doThrow(new RuntimeException("db down")).when(repository).save(any());

        assertThrows(RuntimeException.class, () -> service.claimIncomingUserMessage(
            "conv-1",
            "session-1",
            "hello",
            "msg-1"
        ));
    }

    @Test
    void getRecentHistoryExcludesCurrentInboundMessage() {
        AIMessage oldMessage = new AIMessage("conv-1", "session-1", AIMessage.AIRole.USER, "历史消息");
        oldMessage.setExternalMessageId("msg-0");

        AIMessage currentMessage = new AIMessage("conv-1", "session-1", AIMessage.AIRole.USER, "当前消息");
        currentMessage.setExternalMessageId("msg-1");

        when(repository.findTop100BySessionIdAndTenantIdOrderByTimestampDesc(eq("conv-1"), eq("system")))
            .thenReturn(List.of(currentMessage, oldMessage));

        List<Map<String, String>> history = service.getRecentHistory("conv-1", 20, "msg-1");

        assertEquals(1, history.size());
        assertEquals("历史消息", history.getFirst().get("content"));
        assertEquals("user", history.getFirst().get("role"));
    }

    @Test
    void getRecentHistoryKeepsMostRecentMessagesInChronologicalOrder() {
        AIMessage newestMessage = new AIMessage("conv-1", "session-1", AIMessage.AIRole.USER, "第三条");
        newestMessage.setExternalMessageId("msg-3");

        AIMessage middleMessage = new AIMessage("conv-1", "session-1", AIMessage.AIRole.ASSISTANT, "第二条");
        middleMessage.setExternalMessageId("msg-2");

        AIMessage oldestMessage = new AIMessage("conv-1", "session-1", AIMessage.AIRole.USER, "第一条");
        oldestMessage.setExternalMessageId("msg-1");

        when(repository.findTop100BySessionIdAndTenantIdOrderByTimestampDesc(eq("conv-1"), eq("system")))
            .thenReturn(List.of(newestMessage, middleMessage, oldestMessage));

        List<Map<String, String>> history = service.getRecentHistory("conv-1", 2, null);

        assertEquals(2, history.size());
        assertEquals("assistant", history.get(0).get("role"));
        assertEquals("第二条", history.get(0).get("content"));
        assertEquals("user", history.get(1).get("role"));
        assertEquals("第三条", history.get(1).get("content"));
    }
}
