package com.xiaoyi.site.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record SmsSendRequest(String phone) {}
