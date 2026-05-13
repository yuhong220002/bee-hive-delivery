package com.xiaoyi.youzan.exception;

public class YouzanApiException extends RuntimeException {
    public YouzanApiException(String message) {
        super(message);
    }

    public YouzanApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
