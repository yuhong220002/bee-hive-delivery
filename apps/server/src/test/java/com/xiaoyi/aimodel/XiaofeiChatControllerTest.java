package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.controller.XiaofeiChatController;
import com.xiaoyi.aimodel.dto.XiaofeiChatRequest;
import com.xiaoyi.aimodel.dto.XiaofeiChatResponse;
import com.xiaoyi.aimodel.service.XiaofeiChatService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class XiaofeiChatControllerTest {
    @Mock
    private XiaofeiChatService xiaofeiChatService;

    private XiaofeiChatController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new XiaofeiChatController(xiaofeiChatService);
    }

    @Test
    void chatReturnsSuccess() {
        XiaofeiChatRequest request = new XiaofeiChatRequest(
            "你好",
            java.util.List.of(new XiaofeiChatRequest.HistoryItem("user", "前情提要"))
        );
        when(xiaofeiChatService.chat(request)).thenReturn(new XiaofeiChatResponse("欢迎使用小飞"));

        HttpResponse<?> response = controller.chat("system", request);
        ApiResponse<?> body = (ApiResponse<?>) response.body();

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("欢迎使用小飞", ((XiaofeiChatResponse) body.getData()).reply());
    }

    @Test
    void chatRejectsNonSystemTenant() {
        HttpResponse<?> response = controller.chat("tenant-a", new XiaofeiChatRequest("你好", null));
        ApiResponse<?> body = (ApiResponse<?>) response.body();

        assertEquals(HttpStatus.FORBIDDEN, response.getStatus());
        assertEquals("X-Tenant-Id must be system", body.getMessage());
        verifyNoInteractions(xiaofeiChatService);
    }

    @Test
    void chatReturnsBadRequestWhenServiceRejectsInput() {
        XiaofeiChatRequest request = new XiaofeiChatRequest("", null);
        when(xiaofeiChatService.chat(request)).thenThrow(new IllegalArgumentException("message must not be blank"));

        HttpResponse<?> response = controller.chat("system", request);
        ApiResponse<?> body = (ApiResponse<?>) response.body();

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
        assertEquals("message must not be blank", body.getMessage());
    }
}
