package com.xiaoyi.site.service;

import com.xiaoyi.site.dto.IssueRegistrationInviteCommand;
import com.xiaoyi.site.entity.RegistrationInvite;
import com.xiaoyi.site.enums.InviteIssuerType;
import com.xiaoyi.site.enums.InviteSourceType;
import com.xiaoyi.site.enums.RegistrationInviteStatus;
import com.xiaoyi.site.repository.RegistrationInviteRepository;
import io.micronaut.data.exceptions.DataAccessException;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;
import java.util.List;
import java.util.Optional;

@Singleton
@RequiredArgsConstructor
@Slf4j
public class RegistrationInviteService {

    private static final String CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 6;
    private static final int MAX_GENERATE_RETRY = 8;
    private static final long EXPIRY_HOURS = 24;

    private final RegistrationInviteRepository registrationInviteRepository;

    public RegistrationInvite issueInvite(IssueRegistrationInviteCommand command) {
        validateCommand(command);

        InviteSourceType sourceType = parseSourceType(command.sourceType());
        InviteIssuerType issuerType = parseIssuerType(command.issuerType());
        LocalDateTime now = LocalDateTime.now();

        Optional<RegistrationInvite> existing = registrationInviteRepository
            .findBySourceTypeAndSourceConfigIdAndSourceUserIdAndStatus(
                sourceType,
                command.sourceConfigId().trim(),
                command.sourceUserId().trim(),
                RegistrationInviteStatus.ISSUED
            );

        if (existing.isPresent()) {
            RegistrationInvite current = existing.get();
            if (current.getExpiresAt() != null && current.getExpiresAt().isAfter(now)) {
                log.info(
                    "registration invite reused sourceType={} sourceConfigId={} sourceUserId={} status={} inviteCodeMasked={} issuerType={} issuerId={}",
                    current.getSourceType(),
                    current.getSourceConfigId(),
                    current.getSourceUserId(),
                    current.getStatus(),
                    maskInviteCode(current.getInviteCode()),
                    current.getIssuerType(),
                    current.getIssuerId()
                );
                return current;
            }

            current.setStatus(RegistrationInviteStatus.EXPIRED);
            registrationInviteRepository.update(current);
        }

        RegistrationInvite created = createAndSaveInvite(command, sourceType, issuerType, now);
        log.info(
            "registration invite issued sourceType={} sourceConfigId={} sourceUserId={} status={} inviteCodeMasked={} issuerType={} issuerId={}",
            created.getSourceType(),
            created.getSourceConfigId(),
            created.getSourceUserId(),
            created.getStatus(),
            maskInviteCode(created.getInviteCode()),
            created.getIssuerType(),
            created.getIssuerId()
        );
        return created;
    }

    public Optional<RegistrationInvite> findByInviteCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return registrationInviteRepository.findByInviteCode(code.trim().toUpperCase());
    }

    public boolean verify(String code) {
        Optional<RegistrationInvite> invite = findByInviteCode(code);
        if (invite.isEmpty()) {
            return false;
        }
        RegistrationInvite registrationInvite = invite.get();
        return registrationInvite.getStatus() == RegistrationInviteStatus.ISSUED
            && registrationInvite.getExpiresAt() != null
            && registrationInvite.getExpiresAt().isAfter(LocalDateTime.now());
    }

    public boolean claimAsUsed(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        return registrationInviteRepository.claimAsUsed(id, LocalDateTime.now()) > 0;
    }

    public List<RegistrationInvite> listAll() {
        return registrationInviteRepository.findAll();
    }

    public void revoke(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("邀请码不存在");
        }
        RegistrationInvite invite = registrationInviteRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("邀请码不存在"));
        if (invite.getStatus() != RegistrationInviteStatus.ISSUED) {
            throw new IllegalArgumentException("只能撤销ISSUED状态的邀请码");
        }
        invite.setStatus(RegistrationInviteStatus.REVOKED);
        registrationInviteRepository.update(invite);
    }

    private RegistrationInvite createAndSaveInvite(
        IssueRegistrationInviteCommand command,
        InviteSourceType sourceType,
        InviteIssuerType issuerType,
        LocalDateTime now
    ) {
        for (int i = 0; i < MAX_GENERATE_RETRY; i++) {
            RegistrationInvite invite = new RegistrationInvite();
            invite.setInviteCode(generateCodeString());
            invite.setStatus(RegistrationInviteStatus.ISSUED);
            invite.setSourceType(sourceType);
            invite.setSourceConfigId(command.sourceConfigId().trim());
            invite.setSourceUserId(command.sourceUserId().trim());
            invite.setIssuerType(issuerType);
            invite.setIssuerId(blankToNull(command.issuerId()));
            invite.setIssuedAt(now);
            invite.setExpiresAt(now.plusHours(EXPIRY_HOURS));

            try {
                return registrationInviteRepository.save(invite);
            } catch (DataAccessException ex) {
                if (isDuplicateInviteCodeError(ex)) {
                    continue;
                }
                Optional<RegistrationInvite> existing = registrationInviteRepository
                    .findBySourceTypeAndSourceConfigIdAndSourceUserIdAndStatus(
                        sourceType,
                        command.sourceConfigId().trim(),
                        command.sourceUserId().trim(),
                        RegistrationInviteStatus.ISSUED
                    );
                if (existing.isPresent() && existing.get().getExpiresAt() != null && existing.get().getExpiresAt().isAfter(now)) {
                    return existing.get();
                }
                throw ex;
            }
        }
        throw new IllegalStateException("邀请码生成失败，请稍后重试");
    }

    private boolean isDuplicateInviteCodeError(DataAccessException ex) {
        String message = ex.getMessage();
        return message != null && message.contains("uniq_registration_invite_code");
    }

    private String generateCodeString() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_CHARS.charAt(ThreadLocalRandom.current().nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }

    private void validateCommand(IssueRegistrationInviteCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("发码命令不能为空");
        }
        if (command.sourceType() == null || command.sourceType().isBlank()) {
            throw new IllegalArgumentException("sourceType不能为空");
        }
        if (command.sourceConfigId() == null || command.sourceConfigId().isBlank()) {
            throw new IllegalArgumentException("sourceConfigId不能为空");
        }
        if (command.sourceUserId() == null || command.sourceUserId().isBlank()) {
            throw new IllegalArgumentException("sourceUserId不能为空");
        }
        if (command.issuerType() == null || command.issuerType().isBlank()) {
            throw new IllegalArgumentException("issuerType不能为空");
        }
    }

    private InviteSourceType parseSourceType(String sourceType) {
        try {
            return InviteSourceType.valueOf(sourceType.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("sourceType不支持: " + sourceType);
        }
    }

    private InviteIssuerType parseIssuerType(String issuerType) {
        try {
            return InviteIssuerType.valueOf(issuerType.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("issuerType不支持: " + issuerType);
        }
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public static String maskInviteCode(String inviteCode) {
        if (inviteCode == null || inviteCode.isBlank()) {
            return "***";
        }
        if (inviteCode.length() <= 2) {
            return "**";
        }
        return inviteCode.substring(0, 2) + "****";
    }
}
