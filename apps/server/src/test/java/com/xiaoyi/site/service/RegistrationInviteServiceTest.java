package com.xiaoyi.site.service;

import com.xiaoyi.site.dto.IssueRegistrationInviteCommand;
import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.enums.InviteIssuerType;
import com.xiaoyi.site.enums.InviteSourceType;
import com.xiaoyi.site.enums.RegistrationInviteStatus;
import com.xiaoyi.site.repository.RegistrationInviteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationInviteServiceTest {

    @Mock
    private RegistrationInviteRepository registrationInviteRepository;

    private RegistrationInviteService registrationInviteService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        registrationInviteService = new RegistrationInviteService(registrationInviteRepository);
    }

    @Test
    void issueInvite_shouldCreateFirstInviteForSource() {
        when(registrationInviteRepository.findBySourceTypeAndSourceConfigIdAndSourceUserIdAndStatus(
            InviteSourceType.JUZI, "bot-1", "ext-user-1", RegistrationInviteStatus.ISSUED
        )).thenReturn(Optional.empty());
        when(registrationInviteRepository.save(any(RegistrationInvite.class))).thenAnswer(i -> i.getArgument(0));

        RegistrationInvite invite = registrationInviteService.issueInvite(command("JUZI", "bot-1", "ext-user-1"));

        assertNotNull(invite.getInviteCode());
        assertEquals(6, invite.getInviteCode().length());
        assertEquals(RegistrationInviteStatus.ISSUED, invite.getStatus());
        assertEquals(InviteSourceType.JUZI, invite.getSourceType());
        assertEquals(InviteIssuerType.AI_AGENT, invite.getIssuerType());
    }

    @Test
    void issueInvite_shouldReuseExistingInviteWhenNotExpired() {
        RegistrationInvite existing = buildInvite("ABC123", LocalDateTime.now().plusHours(2));
        when(registrationInviteRepository.findBySourceTypeAndSourceConfigIdAndSourceUserIdAndStatus(
            InviteSourceType.JUZI, "bot-1", "ext-user-1", RegistrationInviteStatus.ISSUED
        )).thenReturn(Optional.of(existing));

        RegistrationInvite invite = registrationInviteService.issueInvite(command("JUZI", "bot-1", "ext-user-1"));

        assertEquals("ABC123", invite.getInviteCode());
        verify(registrationInviteRepository, times(0)).save(any(RegistrationInvite.class));
    }

    @Test
    void issueInvite_shouldGenerateDifferentInviteForDifferentSourceConfig() {
        when(registrationInviteRepository.findBySourceTypeAndSourceConfigIdAndSourceUserIdAndStatus(
            InviteSourceType.JUZI, "bot-1", "ext-user-1", RegistrationInviteStatus.ISSUED
        )).thenReturn(Optional.empty());
        when(registrationInviteRepository.findBySourceTypeAndSourceConfigIdAndSourceUserIdAndStatus(
            InviteSourceType.JUZI, "bot-2", "ext-user-1", RegistrationInviteStatus.ISSUED
        )).thenReturn(Optional.empty());
        when(registrationInviteRepository.save(any(RegistrationInvite.class))).thenAnswer(i -> i.getArgument(0));

        RegistrationInvite first = registrationInviteService.issueInvite(command("JUZI", "bot-1", "ext-user-1"));
        RegistrationInvite second = registrationInviteService.issueInvite(command("JUZI", "bot-2", "ext-user-1"));

        assertNotEquals(first.getInviteCode(), second.getInviteCode());
    }

    @Test
    void issueInvite_shouldExpireOldAndCreateNewInvite() {
        RegistrationInvite expired = buildInvite("OLD001", LocalDateTime.now().minusMinutes(1));
        when(registrationInviteRepository.findBySourceTypeAndSourceConfigIdAndSourceUserIdAndStatus(
            InviteSourceType.JUZI, "bot-1", "ext-user-1", RegistrationInviteStatus.ISSUED
        )).thenReturn(Optional.of(expired));
        when(registrationInviteRepository.save(any(RegistrationInvite.class))).thenAnswer(i -> i.getArgument(0));

        RegistrationInvite newInvite = registrationInviteService.issueInvite(command("JUZI", "bot-1", "ext-user-1"));

        assertEquals(RegistrationInviteStatus.EXPIRED, expired.getStatus());
        assertNotEquals("OLD001", newInvite.getInviteCode());
        verify(registrationInviteRepository).update(eq(expired));
    }

    @Test
    void issueInvite_shouldThrowWhenMissingRequiredField() {
        assertThrows(IllegalArgumentException.class, () ->
            registrationInviteService.issueInvite(new IssueRegistrationInviteCommand("", "bot-1", "ext-user-1", "AI_AGENT", "agent-1"))
        );

        assertThrows(IllegalArgumentException.class, () ->
            registrationInviteService.issueInvite(new IssueRegistrationInviteCommand("JUZI", "", "ext-user-1", "AI_AGENT", "agent-1"))
        );

        assertThrows(IllegalArgumentException.class, () ->
            registrationInviteService.issueInvite(new IssueRegistrationInviteCommand("JUZI", "bot-1", "", "AI_AGENT", "agent-1"))
        );

        assertThrows(IllegalArgumentException.class, () ->
            registrationInviteService.issueInvite(new IssueRegistrationInviteCommand("JUZI", "bot-1", "ext-user-1", "", "agent-1"))
        );
    }

    @Test
    void verify_shouldCheckStatusAndExpiry() {
        RegistrationInvite issued = buildInvite("ABC123", LocalDateTime.now().plusMinutes(5));
        when(registrationInviteRepository.findByInviteCode("ABC123")).thenReturn(Optional.of(issued));
        assertTrue(registrationInviteService.verify("abc123"));

        issued.setStatus(RegistrationInviteStatus.USED);
        assertFalse(registrationInviteService.verify("ABC123"));
    }

    @Test
    void claimAsUsed_shouldDelegateToRepository() {
        when(registrationInviteRepository.claimAsUsed(eq("ri-001"), any(LocalDateTime.class))).thenReturn(1L);
        assertTrue(registrationInviteService.claimAsUsed("ri-001"));

        when(registrationInviteRepository.claimAsUsed(eq("ri-002"), any(LocalDateTime.class))).thenReturn(0L);
        assertFalse(registrationInviteService.claimAsUsed("ri-002"));
    }

    @Test
    void listAndRevoke_shouldWork() {
        RegistrationInvite invite = buildInvite("ABC123", LocalDateTime.now().plusMinutes(5));
        invite.setId("ri-001");
        when(registrationInviteRepository.findAll()).thenReturn(java.util.List.of(invite));
        when(registrationInviteRepository.findById("ri-001")).thenReturn(Optional.of(invite));

        assertEquals(1, registrationInviteService.listAll().size());
        registrationInviteService.revoke("ri-001");

        assertEquals(RegistrationInviteStatus.REVOKED, invite.getStatus());
        verify(registrationInviteRepository).update(eq(invite));
    }

    @Test
    void revoke_shouldRejectTerminalStates() {
        RegistrationInvite usedInvite = buildInvite("ABC123", LocalDateTime.now().plusMinutes(5));
        usedInvite.setId("ri-used");
        usedInvite.setStatus(RegistrationInviteStatus.USED);
        when(registrationInviteRepository.findById("ri-used")).thenReturn(Optional.of(usedInvite));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            registrationInviteService.revoke("ri-used")
        );

        assertEquals("只能撤销ISSUED状态的邀请码", ex.getMessage());
        verify(registrationInviteRepository, never()).update(any(RegistrationInvite.class));
    }

    private IssueRegistrationInviteCommand command(String sourceType, String sourceConfigId, String sourceUserId) {
        return new IssueRegistrationInviteCommand(sourceType, sourceConfigId, sourceUserId, "AI_AGENT", "agent-1");
    }

    private RegistrationInvite buildInvite(String code, LocalDateTime expiresAt) {
        RegistrationInvite invite = new RegistrationInvite();
        invite.setInviteCode(code);
        invite.setStatus(RegistrationInviteStatus.ISSUED);
        invite.setSourceType(InviteSourceType.JUZI);
        invite.setSourceConfigId("bot-1");
        invite.setSourceUserId("ext-user-1");
        invite.setIssuerType(InviteIssuerType.AI_AGENT);
        invite.setExpiresAt(expiresAt);
        return invite;
    }
}
