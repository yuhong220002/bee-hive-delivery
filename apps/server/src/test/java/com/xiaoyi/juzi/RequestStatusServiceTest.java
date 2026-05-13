package com.xiaoyi.juzi;

import com.xiaoyi.juzi.entity.UserRequestStatus;
import com.xiaoyi.juzi.repository.UserRequestStatusRepository;
import com.xiaoyi.juzi.service.RequestStatusService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RequestStatusServiceTest {
    private UserRequestStatusRepository repository;
    private RequestStatusService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(UserRequestStatusRepository.class);
        service = new RequestStatusService(repository);
    }

    @Test
    void checkAndSetStatusInterruptsExistingRequest() {
        UserRequestStatus existing = new UserRequestStatus();
        existing.setRequestId("old-req");
        when(repository.findFirstByConversationIdAndTenantIdAndStatusOrderByCreatedTimeDesc(
            "conv-1", "system", UserRequestStatus.Status.PROCESSING))
            .thenReturn(Optional.of(existing));

        RequestStatusService.StatusClaimResult result = service.checkAndSetStatus("conv-1", "user-1", "system", "msg-1");

        assertEquals(RequestStatusService.ClaimStatus.INTERRUPTED_AND_NEW, result.status());
        verify(repository).updateStatusByRequestId(eq("old-req"), eq(UserRequestStatus.Status.INTERRUPTED), any(LocalDateTime.class));
        verify(repository).save(any(UserRequestStatus.class));
    }

    @Test
    void isValidRequiresMatchingProcessingRequest() {
        UserRequestStatus matching = new UserRequestStatus();
        matching.setRequestId("req-1");
        UserRequestStatus mismatched = new UserRequestStatus();
        mismatched.setRequestId("req-2");

        when(repository.findFirstByConversationIdAndTenantIdAndStatusOrderByCreatedTimeDesc(
            "conv-1", "system", UserRequestStatus.Status.PROCESSING))
            .thenReturn(Optional.of(matching), Optional.of(mismatched), Optional.empty());

        assertTrue(service.isValid("conv-1", "system", "req-1"));
        assertFalse(service.isValid("conv-1", "system", "req-1"));
        assertFalse(service.isValid("conv-1", "system", "req-1"));
    }

    @Test
    void completeMarksOnlyMatchingProcessingRequestAsCompleted() {
        UserRequestStatus matching = new UserRequestStatus();
        matching.setRequestId("req-1");
        UserRequestStatus mismatched = new UserRequestStatus();
        mismatched.setRequestId("req-2");

        when(repository.findFirstByConversationIdAndTenantIdAndStatusOrderByCreatedTimeDesc(
            "conv-1", "system", UserRequestStatus.Status.PROCESSING))
            .thenReturn(Optional.of(matching), Optional.of(mismatched), Optional.empty());

        service.complete("conv-1", "system", "req-1");
        service.complete("conv-1", "system", "req-1");
        service.complete("conv-1", "system", "req-1");

        verify(repository).updateStatusByRequestId(eq("req-1"), eq(UserRequestStatus.Status.COMPLETED), any(LocalDateTime.class));
        verify(repository, never()).updateStatusByRequestId(eq("req-2"), eq(UserRequestStatus.Status.COMPLETED), any(LocalDateTime.class));
    }
}
