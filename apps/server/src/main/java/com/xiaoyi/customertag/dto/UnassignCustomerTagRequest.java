package com.xiaoyi.customertag.dto;

import io.micronaut.serde.annotation.Serdeable;
import lombok.Getter;
import lombok.Setter;

@Serdeable
@Getter
@Setter
public class UnassignCustomerTagRequest {
    private String reason;
}
