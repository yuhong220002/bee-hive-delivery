package com.xiaoyi.juzi.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record JuziWecomAccountExpireUpdateRequest(LocalDateTime expiresAt) {
}
