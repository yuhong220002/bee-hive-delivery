package com.xiaoyi.juzi.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record JuziBotConfigRequest(
    String userId,
    String userName,
    String botName,
    String remark
) {
}
