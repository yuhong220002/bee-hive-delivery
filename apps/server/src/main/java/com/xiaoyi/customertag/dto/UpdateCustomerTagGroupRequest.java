package com.xiaoyi.customertag.dto;

import io.micronaut.serde.annotation.Serdeable;
import lombok.Getter;
import lombok.Setter;

@Serdeable
@Getter
@Setter
public class UpdateCustomerTagGroupRequest {
    private String name;
    private String description;
    private Boolean enabled;
    private Integer sort;
}
