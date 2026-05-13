package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.controller.ExternalSyncController;
import com.xiaoyi.aimodel.dto.ExternalSyncExecuteResponse;
import com.xiaoyi.aimodel.dto.ExternalSyncStatusResponse;
import com.xiaoyi.aimodel.exception.AiExternalSyncConflictException;
import com.xiaoyi.aimodel.exception.AiExternalSyncException;
import com.xiaoyi.aimodel.service.ExternalSyncService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.HttpResponse;
import io.micronaut.security.authentication.Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.OffsetDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ExternalSyncControllerTest {

    @Mock
    private ExternalSyncService externalSyncService;

    private ExternalSyncController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new ExternalSyncController(externalSyncService);
    }

    @Test
    void execute_shouldRejectNonSystemTenant() {
        Authentication auth = Authentication.build("u1", Map.of("roleId", "super_admin"));
        HttpResponse<ApiResponse<ExternalSyncExecuteResponse>> response = controller.execute("tenant-a", "req-1", auth);

        assertEquals(HttpStatus.FORBIDDEN, response.status());
        assertEquals(403, response.body().getCode());
        assertEquals("Only system tenant can execute external metadata sync", response.body().getMessage());
        verifyNoInteractions(externalSyncService);
    }

    @Test
    void execute_shouldRejectNonSuperAdmin() {
        Authentication auth = Authentication.build("u1", Map.of("roleId", "operator"));
        HttpResponse<ApiResponse<ExternalSyncExecuteResponse>> response = controller.execute("system", "req-1", auth);

        assertEquals(HttpStatus.FORBIDDEN, response.status());
        assertEquals(403, response.body().getCode());
        assertEquals("Only system tenant admin can execute external metadata sync", response.body().getMessage());
        verifyNoInteractions(externalSyncService);
    }

    @Test
    void execute_shouldReturnConflict() {
        Authentication auth = Authentication.build("u1", Map.of("roleId", "super_admin"));
        when(externalSyncService.execute("system", "u1", "req-1")).thenThrow(new AiExternalSyncConflictException("同步正在进行中"));

        HttpResponse<ApiResponse<ExternalSyncExecuteResponse>> response = controller.execute("system", "req-1", auth);

        assertEquals(HttpStatus.CONFLICT, response.status());
        assertEquals(409, response.body().getCode());
        assertEquals("同步正在进行中", response.body().getMessage());
    }

    @Test
    void execute_shouldReturnSuccess() {
        Authentication auth = Authentication.build("u1", Map.of("roleId", "super_admin"));
        ExternalSyncExecuteResponse response = new ExternalSyncExecuteResponse(
            "SUCCESS", 1, 2, 3, 4, 5, 6, 7, 8, 12L, "External sync completed successfully.", OffsetDateTime.now()
        );
        when(externalSyncService.execute("system", "u1", "req-1")).thenReturn(response);

        HttpResponse<ApiResponse<ExternalSyncExecuteResponse>> httpResponse = controller.execute("system", "req-1", auth);

        assertEquals(HttpStatus.OK, httpResponse.status());
        assertEquals(0, httpResponse.body().getCode());
        assertEquals("success", httpResponse.body().getMessage());
        assertEquals("SUCCESS", httpResponse.body().getData().status());
        assertEquals(1, httpResponse.body().getData().providersAdded());
        assertEquals(2, httpResponse.body().getData().providersUpdated());
        assertEquals(3, httpResponse.body().getData().providersMissingFromUpstream());
        assertEquals(4, httpResponse.body().getData().providersSkippedManual());
        assertEquals(5, httpResponse.body().getData().modelsAdded());
        assertEquals(6, httpResponse.body().getData().modelsUpdated());
        assertEquals(7, httpResponse.body().getData().modelsMissingFromUpstream());
        assertEquals(8, httpResponse.body().getData().modelsSkippedManual());
        verify(externalSyncService).execute("system", "u1", "req-1");
    }

    @Test
    void status_shouldReturnSuccess() {
        Authentication auth = Authentication.build("u1", Map.of("roleId", "super_admin"));
        when(externalSyncService.getStatus("system")).thenReturn(
            new ExternalSyncStatusResponse(OffsetDateTime.now(), "abc", "SUCCESS")
        );

        assertEquals(HttpStatus.OK, controller.status("system", auth).status());
        verify(externalSyncService).getStatus("system");
    }

    @Test
    void status_shouldReturnServerErrorWhenServiceFails() {
        Authentication auth = Authentication.build("u1", Map.of("roleId", "super_admin"));
        when(externalSyncService.getStatus("system")).thenThrow(new AiExternalSyncException("boom"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, controller.status("system", auth).status());
    }
}
