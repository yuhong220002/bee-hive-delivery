package com.xiaoyi.industryknowledge;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.industryknowledge.controller.IndustryKnowledgeController;
import com.xiaoyi.industryknowledge.dto.CreateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.dto.IndustryKnowledgeResponse;
import com.xiaoyi.industryknowledge.dto.UpdateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.entity.IndustryKnowledge;
import com.xiaoyi.industryknowledge.exception.IndustryKnowledgeNotFoundException;
import com.xiaoyi.industryknowledge.service.IndustryKnowledgeService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.security.authentication.Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

class IndustryKnowledgeControllerTest {
    @Mock
    private IndustryKnowledgeService industryKnowledgeService;
    @Mock
    private Authentication authentication;

    private IndustryKnowledgeController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new IndustryKnowledgeController(industryKnowledgeService);
    }

    @Test
    void listReturnsItems() {
        when(industryKnowledgeService.list()).thenReturn(List.of(buildKnowledge()));

        HttpResponse<ApiResponse<List<IndustryKnowledgeResponse>>> response = controller.list();

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(1, response.body().getData().size());
    }

    @Test
    void detailReturnsNotFound() {
        when(industryKnowledgeService.detail("missing")).thenThrow(new IndustryKnowledgeNotFoundException("行业知识不存在"));

        HttpResponse<ApiResponse<IndustryKnowledgeResponse>> response = controller.detail("missing");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
        assertEquals(404, response.body().getCode());
    }

    @Test
    void createReturnsCreated() {
        CreateIndustryKnowledgeRequest request = new CreateIndustryKnowledgeRequest("问题", "回答");
        when(authentication.getAttributes()).thenReturn(Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("alice");
        when(industryKnowledgeService.create("tenant-a", request, "alice")).thenReturn(buildKnowledge());

        HttpResponse<ApiResponse<IndustryKnowledgeResponse>> response = controller.create("tenant-a", request, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertEquals("这款精华适合什么肤质？", response.body().getData().question());
    }

    @Test
    void updateReturnsOk() {
        UpdateIndustryKnowledgeRequest request = new UpdateIndustryKnowledgeRequest("问题", "回答");
        when(authentication.getAttributes()).thenReturn(Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("alice");
        when(industryKnowledgeService.update("tenant-a", "knowledge-1", request, "alice")).thenReturn(buildKnowledge());

        HttpResponse<ApiResponse<IndustryKnowledgeResponse>> response = controller.update("tenant-a", "knowledge-1", request, authentication);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("适合干性至混合性肌肤", response.body().getData().answer());
    }

    @Test
    void deleteReturnsOk() {
        when(authentication.getAttributes()).thenReturn(Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("alice");

        HttpResponse<ApiResponse<Void>> response = controller.delete("tenant-a", "knowledge-1", authentication);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertNull(response.body().getData());
    }

    private IndustryKnowledge buildKnowledge() {
        IndustryKnowledge knowledge = new IndustryKnowledge();
        knowledge.setId("knowledge-1");
        knowledge.setTenantId("tenant-a");
        knowledge.setQuestion("这款精华适合什么肤质？");
        knowledge.setAnswer("适合干性至混合性肌肤");
        knowledge.setCreatedTime(LocalDateTime.of(2026, 4, 19, 10, 0, 0));
        knowledge.setUpdatedTime(LocalDateTime.of(2026, 4, 19, 11, 0, 0));
        return knowledge;
    }
}
