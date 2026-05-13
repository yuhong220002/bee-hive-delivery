package com.xiaoyi.industryknowledge;

import com.xiaoyi.audit.service.AuditService;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.industryknowledge.dto.CreateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.dto.UpdateIndustryKnowledgeRequest;
import com.xiaoyi.industryknowledge.entity.IndustryKnowledge;
import com.xiaoyi.industryknowledge.exception.IndustryKnowledgeNotFoundException;
import com.xiaoyi.industryknowledge.repository.IndustryKnowledgeRepository;
import com.xiaoyi.industryknowledge.service.IndustryKnowledgeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IndustryKnowledgeServiceTest {
    @Mock
    private IndustryKnowledgeRepository industryKnowledgeRepository;
    @Mock
    private TenantContextAccessor tenantContextAccessor;
    @Mock
    private AuditService auditService;

    private IndustryKnowledgeService industryKnowledgeService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(tenantContextAccessor.withTenantId(anyString(), any(Supplier.class)))
            .thenAnswer(invocation -> {
                @SuppressWarnings("unchecked")
                Supplier<Object> supplier = invocation.getArgument(1);
                return supplier.get();
            });
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(1);
            runnable.run();
            return null;
        }).when(tenantContextAccessor).withTenantId(anyString(), any(Runnable.class));
        when(tenantContextAccessor.getRequiredTenantId()).thenReturn("tenant-a");
        industryKnowledgeService = new IndustryKnowledgeService(industryKnowledgeRepository, tenantContextAccessor, auditService);
    }

    @Test
    void listShouldReadCurrentTenantData() {
        when(industryKnowledgeRepository.findByTenantIdOrderByUpdatedTimeDesc("tenant-a")).thenReturn(List.of(buildKnowledge()));

        List<IndustryKnowledge> result = industryKnowledgeService.list();

        assertEquals(1, result.size());
        assertEquals("这款精华适合什么肤质？", result.get(0).getQuestion());
    }

    @Test
    void detailShouldThrowWhenMissing() {
        when(industryKnowledgeRepository.findByIdAndTenantId("missing", "tenant-a")).thenReturn(Optional.empty());

        assertThrows(IndustryKnowledgeNotFoundException.class, () -> industryKnowledgeService.detail("missing"));
    }

    @Test
    void createShouldSaveSuccessfully() {
        CreateIndustryKnowledgeRequest request = new CreateIndustryKnowledgeRequest("这款精华适合什么肤质？", "适合干性至混合性肌肤");
        when(industryKnowledgeRepository.save(any(IndustryKnowledge.class))).thenAnswer(invocation -> {
            IndustryKnowledge knowledge = invocation.getArgument(0);
            knowledge.setId("knowledge-1");
            knowledge.setCreatedTime(LocalDateTime.of(2026, 4, 19, 10, 0, 0));
            knowledge.setUpdatedTime(LocalDateTime.of(2026, 4, 19, 10, 0, 0));
            return knowledge;
        });

        IndustryKnowledge result = industryKnowledgeService.create("tenant-a", request, "alice");

        assertEquals("knowledge-1", result.getId());
        assertEquals("这款精华适合什么肤质？", result.getQuestion());
        verify(auditService).record(eq("alice"), eq("USER"), any(), eq("INDUSTRY_KNOWLEDGE"), eq("knowledge-1"), eq("SUCCESS"), any(), any());
    }

    @Test
    void updateShouldPersistChanges() {
        IndustryKnowledge existing = buildKnowledge();
        when(industryKnowledgeRepository.findByIdAndTenantId("knowledge-1", "tenant-a")).thenReturn(Optional.of(existing));
        when(industryKnowledgeRepository.update(any(IndustryKnowledge.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IndustryKnowledge result = industryKnowledgeService.update(
            "tenant-a",
            "knowledge-1",
            new UpdateIndustryKnowledgeRequest("孕期可以用吗？", "建议使用孕妇专用温和系列"),
            "alice"
        );

        assertEquals("孕期可以用吗？", result.getQuestion());
        assertEquals("建议使用孕妇专用温和系列", result.getAnswer());
    }

    @Test
    void deleteShouldRemoveRecord() {
        IndustryKnowledge existing = buildKnowledge();
        when(industryKnowledgeRepository.findByIdAndTenantId("knowledge-1", "tenant-a")).thenReturn(Optional.of(existing));

        industryKnowledgeService.delete("tenant-a", "knowledge-1", "alice");

        verify(industryKnowledgeRepository).delete(existing);
        verify(auditService).record(eq("alice"), eq("USER"), any(), eq("INDUSTRY_KNOWLEDGE"), eq("knowledge-1"), eq("SUCCESS"), any(), any());
    }

    @Test
    void createShouldRejectBlankQuestion() {
        assertThrows(
            IllegalArgumentException.class,
            () -> industryKnowledgeService.create("tenant-a", new CreateIndustryKnowledgeRequest(" ", "answer"), "alice")
        );
    }

    private IndustryKnowledge buildKnowledge() {
        IndustryKnowledge knowledge = new IndustryKnowledge();
        knowledge.setId("knowledge-1");
        knowledge.setTenantId("tenant-a");
        knowledge.setQuestion("这款精华适合什么肤质？");
        knowledge.setAnswer("适合干性至混合性肌肤");
        knowledge.setCreatedTime(LocalDateTime.of(2026, 4, 19, 10, 0, 0));
        knowledge.setUpdatedTime(LocalDateTime.of(2026, 4, 19, 10, 0, 0));
        return knowledge;
    }
}
