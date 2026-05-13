package com.xiaoyi.integration.fusion.exception;

public class FusionOperationException extends RuntimeException {
    private final String errorCode;
    private final int httpStatus;

    public FusionOperationException(String errorCode, int httpStatus, String message) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
