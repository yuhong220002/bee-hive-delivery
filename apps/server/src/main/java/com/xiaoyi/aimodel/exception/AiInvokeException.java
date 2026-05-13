package com.xiaoyi.aimodel.exception;

import com.xiaoyi.aimodel.enums.AiInvokeErrorCode;
import io.micronaut.http.HttpStatus;

public class AiInvokeException extends RuntimeException {
    private final AiInvokeErrorCode errorCode;
    private final HttpStatus httpStatus;

    public AiInvokeException(AiInvokeErrorCode errorCode, HttpStatus httpStatus, String message) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public AiInvokeErrorCode getErrorCode() {
        return errorCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
