package com.xiaoyi.juzi.dto;

import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record JuziWecomAccountResponse(
    String id,
    String tenantId,
    String tokenMasked,
    String imBotId,
    String botWxId,
    String wecomUserId,
    String botNickName,
    JuziWecomAccountBinding.AccountStatus status,
    String remark,
    LocalDateTime expiresAt,
    LocalDateTime createdTime,
    LocalDateTime updatedTime
) {
    public static JuziWecomAccountResponse from(JuziWecomAccountBinding binding) {
        return new JuziWecomAccountResponse(
            binding.getId(),
            binding.getTenantId(),
            mask(binding.getTokenValue()),
            binding.getImBotId(),
            binding.getBotWxId(),
            binding.getWecomUserId(),
            binding.getBotNickName(),
            binding.getStatus(),
            binding.getRemark(),
            binding.getExpiresAt(),
            binding.getCreatedTime(),
            binding.getUpdatedTime()
        );
    }

    private static String mask(String token) {
        if (token == null || token.isBlank()) {
            return "***";
        }
        String value = token.trim();
        if (value.length() <= 6) {
            return "***";
        }
        return value.substring(0, 3) + "***" + value.substring(value.length() - 3);
    }
}
