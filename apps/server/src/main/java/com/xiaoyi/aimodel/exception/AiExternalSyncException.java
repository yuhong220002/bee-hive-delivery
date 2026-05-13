package com.xiaoyi.aimodel.exception;

public class AiExternalSyncException extends RuntimeException {
    public AiExternalSyncException(String message) {
        super(message);
    }

    public AiExternalSyncException(String message, Throwable cause) {
        super(message, cause);
    }
}
