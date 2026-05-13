package com.xiaoyi.customerasset.dto;

import com.xiaoyi.customerasset.enums.CustomerAssetStatus;
import io.micronaut.serde.annotation.Serdeable;
import lombok.Getter;
import lombok.Setter;

@Serdeable
@Getter
@Setter
public class UpdateCustomerAssetStatusRequest {
    private CustomerAssetStatus status;
}
