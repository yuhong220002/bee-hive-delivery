package com.xiaoyi.juzi.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity(name = "xy_juzi_wecom_account_binding")
    @Table(
    name = "xy_juzi_wecom_account_binding",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_juzi_wecom_account_binding_tenant_bot", columnNames = {"tenant_id", "im_bot_id"})
    },
    indexes = {
        @Index(name = "idx_juzi_wecom_account_binding_tenant_status", columnList = "tenant_id,status"),
        @Index(name = "idx_juzi_wecom_account_binding_expires", columnList = "expires_at"),
        @Index(name = "idx_juzi_wecom_account_binding_im_bot", columnList = "im_bot_id")
    }
)
@Getter
@Setter
public class JuziWecomAccountBinding extends BaseModel {
    @Column(name = "token_value", nullable = false, length = 500)
    private String tokenValue;

    @Column(name = "im_bot_id", length = 128)
    private String imBotId;

    @Column(name = "bot_wx_id", length = 128)
    private String botWxId;

    @Column(name = "wecom_user_id", length = 128)
    private String wecomUserId;

    @Column(name = "bot_nick_name", length = 255)
    private String botNickName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Column(name = "remark", length = 500)
    private String remark;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    public enum AccountStatus {
        ACTIVE,
        DISABLED,
        EXPIRED
    }

    public boolean isUsableAt(LocalDateTime now) {
        if (status != AccountStatus.ACTIVE) {
            return false;
        }
        return expiresAt == null || expiresAt.isAfter(now);
    }
}
