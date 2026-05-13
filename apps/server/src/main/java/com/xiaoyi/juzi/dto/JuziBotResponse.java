package com.xiaoyi.juzi.dto;

import com.xiaoyi.juzi.entity.JuziBot;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record JuziBotResponse(
    String id,
    String tenantId,
    String userId,
    String userName,
    String imBotId,
    String botName,
    String displayName,
    JuziBot.BotStatus status,
    LocalDateTime firstDetectedAt,
    LocalDateTime lastActivityAt,
    Long messageCount,
    Boolean isDefault,
    Boolean available,
    String remark,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
    public static JuziBotResponse from(JuziBot bot) {
        return new JuziBotResponse(
            bot.getId(),
            bot.getTenantId(),
            bot.getUserId(),
            bot.getUserName(),
            bot.getImBotId(),
            bot.getBotName(),
            bot.getDisplayName(),
            bot.getStatus(),
            bot.getFirstDetectedAt(),
            bot.getLastActivityAt(),
            bot.getMessageCount(),
            bot.getIsDefault(),
            bot.isAvailable(),
            bot.getRemark(),
            bot.getCreatedTime(),
            bot.getUpdatedTime()
        );
    }
}
