package com.xiaoyi.juzi;

import com.xiaoyi.chat.repository.ChatEventRepository;
import com.xiaoyi.chat.repository.ChatMessageRepository;
import com.xiaoyi.chat.repository.ChatParticipantRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.dto.MessageCallbackResponse;
import com.xiaoyi.juzi.repository.AIMessageRepository;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import com.xiaoyi.tenant.entity.Tenant;
import com.xiaoyi.tenant.repository.TenantRepository;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class MessageCallbackControllerIntegrationTest {
    @Inject
    @Client("/")
    HttpClient httpClient;

    @Inject
    AIMessageRepository aiMessageRepository;

    @Inject
    ChatEventRepository chatEventRepository;

    @Inject
    ChatMessageRepository chatMessageRepository;

    @Inject
    ChatParticipantRepository chatParticipantRepository;

    @Inject
    TenantContextAccessor tenantContextAccessor;

    @Inject
    JuziWecomAccountBindingService juziWecomAccountBindingService;

    @Inject
    TenantRepository tenantRepository;

    @Test
    void callbackStoresChatDomainRecordsAndReturnsSuccessWhenGatewayUnsupported() {
        tenantContextAccessor.withTenantId("tenant-a", () -> {
            if (tenantRepository.findByTenantId("tenant-a").isEmpty()) {
                Tenant tenant = new Tenant();
                tenant.setName("Tenant A");
                tenantRepository.save(tenant);
            }
            return null;
        });
        juziWecomAccountBindingService.createOrUpdateBinding(
            "tenant-a",
            "token-it-1",
            "it-bot-1",
            "it-wxid-1",
            "it-wecom-1",
            "it-bot-name-1",
            "test",
            null
        );

        // 使用空消息内容，触发 gateway unsupported 响应
        HttpRequest<String> request = HttpRequest.POST(
            "/chatly/callback/message",
            """
                {
                  "data": {
                    "messageId": "it-msg-1",
                    "type": "7",
                    "botId": "it-bot-1",
                    "token": "token-it-1",
                    "contactId": "it-contact-1",
                    "contactName": "集成客户",
                    "avatar": "https://img.example.com/avatar.png",
                    "contactType": 1,
                    "source": 6,
                    "timestamp": "1743120000000",
                    "chatExternalUserId": "it-customer-1",
                    "chatId": "it-chat-1",
                    "payload": {"text": ""}
                  }
                }
                """
        ).contentType("application/json");

        HttpResponse<MessageCallbackResponse> response = httpClient.toBlocking().exchange(request, MessageCallbackResponse.class);

        System.out.println("manual-qa-response=" + response.body());

        assertEquals(200, response.code());
        assertEquals(0, response.body().errcode());
        assertEquals("消息内容为空，已跳过处理", response.body().errmsg());

        long aiAuditCount = tenantContextAccessor.withTenantId("tenant-a", () ->
            aiMessageRepository.countByConversationIdAndTenantId("it-chat-1", "tenant-a")
        );
        assertTrue(aiAuditCount >= 1);

        long chatEventCount = tenantContextAccessor.withTenantId("tenant-a", () ->
            chatEventRepository.findByProcessingStatusAndTenantIdOrderByReceivedAtAsc(
                com.xiaoyi.chat.entity.ChatEventProcessingStatus.NORMALIZED,
                "tenant-a"
            ).size()
        );
        assertTrue(chatEventCount >= 1);

        long chatMessageCount = tenantContextAccessor.withTenantId("tenant-a", () ->
            chatMessageRepository.findByConversationKeyAndTenantIdOrderByOccurredAtAsc("it-chat-1", "tenant-a").size()
        );
        assertTrue(chatMessageCount >= 1);

        boolean participantExists = tenantContextAccessor.withTenantId("tenant-a", () ->
            chatParticipantRepository.findByCustomerKeyAndTenantId("it-customer-1", "tenant-a").isPresent()
        );
        assertTrue(participantExists);
    }
}
