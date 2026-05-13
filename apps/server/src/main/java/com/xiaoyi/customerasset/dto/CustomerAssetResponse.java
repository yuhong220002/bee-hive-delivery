package com.xiaoyi.customerasset.dto;

import com.xiaoyi.customerasset.entity.CustomerAsset;
import com.xiaoyi.customerasset.enums.CustomerAssetStatus;
import io.micronaut.serde.annotation.Serdeable;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Serdeable
@Getter
@Builder
public class CustomerAssetResponse {
    private String id;
    private String tenantId;
    private String displayName;
    private String mobile;
    private String email;
    private String avatar;
    private Integer gender;
    private String company;
    private String remark;
    private CustomerAssetStatus status;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;

    public static CustomerAssetResponse from(CustomerAsset entity) {
        return CustomerAssetResponse.builder()
            .id(entity.getId())
            .tenantId(entity.getTenantId())
            .displayName(entity.getDisplayName())
            .mobile(entity.getMobile())
            .email(entity.getEmail())
            .avatar(entity.getAvatar())
            .gender(entity.getGender())
            .company(entity.getCompany())
            .remark(entity.getRemark())
            .status(entity.getStatus())
            .createdTime(entity.getCreatedTime())
            .updatedTime(entity.getUpdatedTime())
            .build();
    }
}
