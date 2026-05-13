package com.xiaoyi.aimodel;

import com.xiaoyi.aimodel.tools.impl.InviteCodeTool;
import com.xiaoyi.site.dto.IssueRegistrationInviteCommand;
import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.enums.InviteIssuerType;
import com.xiaoyi.site.enums.InviteSourceType;
import com.xiaoyi.site.enums.RegistrationInviteStatus;
import com.xiaoyi.site.service.RegistrationInviteService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InviteCodeToolTest {

    @Test
    void shouldExposePromptInstruction() {
        RegistrationInviteService registrationInviteService = mock(RegistrationInviteService.class);
        InviteCodeTool inviteCodeTool = new InviteCodeTool(registrationInviteService);

        String instruction = inviteCodeTool.promptInstruction();

        org.junit.jupiter.api.Assertions.assertTrue(instruction.contains("generate_invite_code"));
        org.junit.jupiter.api.Assertions.assertTrue(instruction.contains("<TOOL name=\"generate_invite_code\">"));
        org.junit.jupiter.api.Assertions.assertTrue(instruction.contains("<EXECUTION>"));
        org.junit.jupiter.api.Assertions.assertTrue(instruction.contains("不得复用对话历史中的任何邀请码"));
    }

    @Test
    void shouldReturnInviteCodeAndExpiry() {
        RegistrationInviteService registrationInviteService = mock(RegistrationInviteService.class);
        RegistrationInvite inviteCode = new RegistrationInvite();
        inviteCode.setInviteCode("ABC123");
        inviteCode.setExpiresAt(LocalDateTime.of(2026, 4, 3, 12, 0, 0));
        inviteCode.setStatus(RegistrationInviteStatus.ISSUED);
        inviteCode.setSourceType(InviteSourceType.JUZI);
        inviteCode.setIssuerType(InviteIssuerType.AI_AGENT);
        when(registrationInviteService.issueInvite(new IssueRegistrationInviteCommand("JUZI", "bot-1", "ext-user-1", "AI_AGENT", "agent-1")))
            .thenReturn(inviteCode);

        InviteCodeTool inviteCodeTool = new InviteCodeTool(registrationInviteService);
        Object runtimeTool = inviteCodeTool.createRuntimeTool("JUZI", "bot-1", "ext-user-1", "agent-1");
        String result = invokeGenerateInviteCode(runtimeTool);

        assertEquals("邀请码：ABC123，有效期至：2026-04-03 12:00:00", result);
        verify(registrationInviteService).issueInvite(new IssueRegistrationInviteCommand("JUZI", "bot-1", "ext-user-1", "AI_AGENT", "agent-1"));
    }

    @Test
    void shouldReturnExplicitMessageWhenExternalUserMissing() {
        RegistrationInviteService registrationInviteService = mock(RegistrationInviteService.class);

        InviteCodeTool inviteCodeTool = new InviteCodeTool(registrationInviteService);
        Object runtimeTool = inviteCodeTool.createRuntimeTool("JUZI", "bot-1", null, "agent-1");
        String result = invokeGenerateInviteCode(runtimeTool);

        assertEquals("当前会话未识别到可用的邀请锚点，暂时无法生成专属邀请码。", result);
    }

    private String invokeGenerateInviteCode(Object runtimeTool) {
        try {
            var method = runtimeTool.getClass().getDeclaredMethod("generateInviteCode");
            method.setAccessible(true);
            return (String) method.invoke(runtimeTool);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
