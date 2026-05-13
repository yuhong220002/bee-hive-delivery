package com.xiaoyi.site.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.github.f4b6a3.ulid.UlidCreator;
import com.xiaoyi.site.enums.InviteIssuerType;
import com.xiaoyi.site.enums.InviteSourceType;
import com.xiaoyi.site.enums.RegistrationInviteStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity(name = "xy_registration_invite")
@Table(uniqueConstraints = {
    @UniqueConstraint(name = "uniq_registration_invite_code", columnNames = {"invite_code"})
})
@Getter
@Setter
public class RegistrationInvite {

    @Id
    private String id;

    @Column(name = "invite_code", nullable = false, length = 16)
    private String inviteCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private RegistrationInviteStatus status = RegistrationInviteStatus.ISSUED;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 32)
    private InviteSourceType sourceType;

    @Column(name = "source_config_id", nullable = false, length = 128)
    private String sourceConfigId;

    @Column(name = "source_user_id", nullable = false, length = 128)
    private String sourceUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "issuer_type", nullable = false, length = 32)
    private InviteIssuerType issuerType;

    @Column(name = "issuer_id", length = 128)
    private String issuerId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "created_time", nullable = false)
    private LocalDateTime createdTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "updated_time", nullable = false)
    private LocalDateTime updatedTime;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (id == null) {
            id = UlidCreator.getUlid().toString();
        }
        if (issuedAt == null) {
            issuedAt = now;
        }
        if (createdTime == null) {
            createdTime = now;
        }
        if (updatedTime == null) {
            updatedTime = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedTime = LocalDateTime.now();
    }
}
