package com.xiaoyi.scheduler.spi;

public record TaskChunkContext(
    String tenantId,
    String runId,
    String chunkId,
    int chunkNo,
    String paramsJson,
    int retryCount
) {
}
