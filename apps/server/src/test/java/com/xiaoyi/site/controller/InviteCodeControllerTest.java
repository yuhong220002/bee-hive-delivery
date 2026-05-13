package com.xiaoyi.site.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.site.dto.IssueRegistrationInviteCommand;
import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.enums.RegistrationInviteStatus;
import com.xiaoyi.site.service.RegistrationInviteService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.security.authentication.Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InviteCodeControllerTest {

    @Mock
    private RegistrationInviteService registrationInviteService;

    private InviteCodeController controller;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new InviteCodeController(registrationInviteService);
        authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("operator-001");
    }

    // --- generate ---

    @Test
    void generate_shouldReturn200WhenValid() {
        RegistrationInvite ic = new RegistrationInvite();
        ic.setInviteCode("ABC123");
        ic.setStatus(RegistrationInviteStatus.ISSUED);
        when(registrationInviteService.issueInvite(new IssueRegistrationInviteCommand(
            "DIRECT", "admin-console", "operator-001", "ADMIN", "operator-001"
        ))).thenReturn(ic);

        HttpResponse<ApiResponse<List<RegistrationInvite>>> resp = controller.generate(authentication);

        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
        assertEquals(1, resp.body().getData().size());
        verify(registrationInviteService).issueInvite(new IssueRegistrationInviteCommand(
            "DIRECT", "admin-console", "operator-001", "ADMIN", "operator-001"
        ));
    }

    // --- list ---

    @Test
    void list_shouldReturn200() {
        RegistrationInvite ic1 = new RegistrationInvite();
        RegistrationInvite ic2 = new RegistrationInvite();
        when(registrationInviteService.listAll()).thenReturn(List.of(ic1, ic2));

        HttpResponse<ApiResponse<List<RegistrationInvite>>> resp = controller.list();

        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
        assertEquals(2, resp.body().getData().size());
    }

    // --- disable ---

    @Test
    void disable_shouldReturn200OnSuccess() {
        doNothing().when(registrationInviteService).revoke("ic-001");

        HttpResponse<ApiResponse<Void>> resp = controller.disable("ic-001");

        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
        verify(registrationInviteService).revoke("ic-001");
    }

    @Test
    void disable_shouldReturn400WhenNotFound() {
        doThrow(new IllegalArgumentException("邀请码不存在")).when(registrationInviteService).revoke("nonexist");

        HttpResponse<ApiResponse<Void>> resp = controller.disable("nonexist");

        assertEquals(HttpStatus.BAD_REQUEST, resp.status());
        assertEquals(400, resp.body().getCode());
        assertEquals("邀请码不存在", resp.body().getMessage());
    }
}
