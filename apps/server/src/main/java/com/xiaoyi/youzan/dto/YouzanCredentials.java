package com.xiaoyi.youzan.dto;

public record YouzanCredentials(
    String clientId,
    String clientSecret,
    String grantId
) {
}
