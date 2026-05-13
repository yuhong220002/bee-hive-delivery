package com.xiaoyi.aiproduct.exception;

import com.xiaoyi.aiproduct.dto.AiProductImportResponse;

public class AiProductImportException extends RuntimeException {
    private final AiProductImportResponse response;

    public AiProductImportException(String message, AiProductImportResponse response) {
        super(message);
        this.response = response;
    }

    public AiProductImportResponse getResponse() {
        return response;
    }
}
