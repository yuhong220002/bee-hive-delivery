package com.xiaoyi.scheduler.spi;

public record ChunkExecutionResult(
    long processedCount,
    long successCount,
    long failedCount,
    long skippedCount,
    String progressStage,
    String progressMessage,
    String errorMessage
) {
    public static ChunkExecutionResult success(
        long processedCount,
        long successCount,
        long failedCount,
        long skippedCount,
        String progressStage,
        String progressMessage
    ) {
        return new ChunkExecutionResult(
            processedCount,
            successCount,
            failedCount,
            skippedCount,
            progressStage,
            progressMessage,
            null
        );
    }
}
