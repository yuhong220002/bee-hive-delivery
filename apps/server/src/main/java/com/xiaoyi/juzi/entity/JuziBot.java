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

@Entity(name = "xy_juzi_bot")
@Table(
    name = "xy_juzi_bot",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_juzi_bot_tenant_user", columnNames = {"tenant_id", "user_id"}),
        @UniqueConstraint(name = "uniq_juzi_bot_tenant_im_bot", columnNames = {"tenant_id", "im_bot_id"})
    },
    indexes = {
        @Index(name = "idx_juzi_bot_tenant_status", columnList = "tenant_id,status"),
        @Index(name = "idx_juzi_bot_last_activity", columnList = "last_activity_at")
    }
)
@Getter
@Setter
public class JuziBot extends BaseModel {
    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @Column(name = "user_name", length = 100)
    private String userName;

    @Column(name = "im_bot_id", nullable = false, length = 128)
    private String imBotId;

    @Column(name = "bot_name", length = 100)
    private String botName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BotStatus status = BotStatus.PENDING;

    @Column(name = "first_detected_at")
    private LocalDateTime firstDetectedAt;

    @Column(name = "last_activity_at")
    private LocalDateTime lastActivityAt;

    @Column(name = "message_count", nullable = false)
    private Long messageCount = 0L;

    @Column(name = "is_default", nullable = false)
    private Boolean isDefault = false;

    @Column(name = "remark", length = 500)
    private String remark;

    public enum BotStatus {
        ACTIVE,
        INACTIVE,
        PENDING
    }

    public void recordActivity() {
        lastActivityAt = LocalDateTime.now();
        messageCount = messageCount == null ? 1L : messageCount + 1;
    }

    public boolean isAvailable() {
        return status == BotStatus.ACTIVE
            && imBotId != null && !imBotId.isBlank();
    }

    public String getDisplayName() {
        if (botName != null && !botName.isBlank()) {
            return botName;
        }
        if (userName != null && !userName.isBlank()) {
            return userName + "的机器人";
        }
        if (imBotId == null || imBotId.isBlank()) {
            return "未命名机器人";
        }
        return "机器人-" + imBotId.substring(0, Math.min(8, imBotId.length()));
    }
}
