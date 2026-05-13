package com.xiaoyi.youzan.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record YouzanProbeSummaryResponse(
    YouzanProbeResultResponse orders,
    YouzanProbeResultResponse customers,
    YouzanProbeResultResponse tags
) {
}
