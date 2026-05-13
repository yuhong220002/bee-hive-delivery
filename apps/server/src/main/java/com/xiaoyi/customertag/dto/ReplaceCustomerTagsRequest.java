package com.xiaoyi.customertag.dto;

import io.micronaut.serde.annotation.Serdeable;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Serdeable
@Getter
@Setter
public class ReplaceCustomerTagsRequest {
    private List<String> tagIds;
    private String reason;
}
