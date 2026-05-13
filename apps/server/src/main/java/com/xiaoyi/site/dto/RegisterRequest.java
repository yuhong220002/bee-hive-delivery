package com.xiaoyi.site.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record RegisterRequest(
    String companyName,
    String name,
    String phone,
    String smsCode,
    String password,
    String inviteCode
) {}
