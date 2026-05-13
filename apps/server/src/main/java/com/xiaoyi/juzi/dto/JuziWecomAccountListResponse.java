package com.xiaoyi.juzi.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record JuziWecomAccountListResponse(List<JuziWecomAccountResponse> accounts, long total) {
}
