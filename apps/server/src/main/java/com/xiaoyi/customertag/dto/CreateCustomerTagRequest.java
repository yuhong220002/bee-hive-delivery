package com.xiaoyi.customertag.dto;

import io.micronaut.serde.annotation.Serdeable;
import lombok.Getter;
import lombok.Setter;

@Serdeable
@Getter
@Setter
public class CreateCustomerTagRequest {
    private String groupId;
    private String sourceType;
    private String name;
    private String code;
    private String description;
    private String color;
    private Boolean enabled;
    private Integer sort;
}
