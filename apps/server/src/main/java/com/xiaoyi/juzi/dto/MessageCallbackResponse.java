package com.xiaoyi.juzi.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record MessageCallbackResponse(int errcode, String errmsg) {
    public static MessageCallbackResponse success() {
        return new MessageCallbackResponse(0, "success");
    }

    public static MessageCallbackResponse success(String message) {
        return new MessageCallbackResponse(0, message);
    }

    public static MessageCallbackResponse error(String message) {
        return new MessageCallbackResponse(1, message);
    }

    public static MessageCallbackResponse error(int code, String message) {
        return new MessageCallbackResponse(code, message);
    }
}
