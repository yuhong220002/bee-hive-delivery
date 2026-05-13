package com.xiaoyi.juzi.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record JuziWecomAccountCreateRequest(
    String tokenValue,
    String imBotId,
    String botWxId,
    String wecomUserId,
    String botNickName,
    String remark,
    LocalDateTime expiresAt
) {
}
