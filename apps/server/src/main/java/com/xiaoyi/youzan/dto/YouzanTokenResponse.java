package com.xiaoyi.youzan.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record YouzanTokenResponse(
    @JsonProperty("success") Boolean success,
    @JsonProperty("code") Integer code,
    @JsonProperty("data") TokenData data,
    @JsonProperty("message") String message
) {
    public boolean isSuccess() {
        return Boolean.TRUE.equals(success) && data != null && data.accessToken() != null && !data.accessToken().isBlank();
    }

    public String accessToken() {
        return data == null ? null : data.accessToken();
    }

    public String errorMessage() {
        if (message != null && !message.isBlank()) {
            return message;
        }
        return "unknown youzan token error";
    }

    @Serdeable
    public record TokenData(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("refresh_token") String refreshToken,
        @JsonProperty("expires") Long expires,
        @JsonProperty("scope") String scope,
        @JsonProperty("authority_id") String authorityId
    ) {
    }
}
