package com.xiaoyi.juzi.dto;

import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record JuziWecomAccountStatusUpdateRequest(JuziWecomAccountBinding.AccountStatus status) {
}
