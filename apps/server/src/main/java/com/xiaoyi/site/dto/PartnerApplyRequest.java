package com.xiaoyi.site.dto;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record PartnerApplyRequest(
    String company,
    String contact,
    String phone,
    String resource
) {
}
