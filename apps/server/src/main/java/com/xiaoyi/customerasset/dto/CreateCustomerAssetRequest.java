package com.xiaoyi.customerasset.dto;

import io.micronaut.serde.annotation.Serdeable;
import lombok.Getter;
import lombok.Setter;

@Serdeable
@Getter
@Setter
public class CreateCustomerAssetRequest {
    private String displayName;
    private String mobile;
    private String email;
    private String avatar;
    private Integer gender;
    private String company;
    private String remark;
}
