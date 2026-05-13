package com.xiaoyi.youzan.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
    name = "xy_youzan_credential",
    uniqueConstraints = @UniqueConstraint(
        name = "uniq_youzan_credential_tenant",
        columnNames = {"tenant_id"}
    )
)
@Getter
@Setter
public class YouzanCredential extends BaseModel {
    @Column(name = "client_id", nullable = false, length = 128)
    private String clientId;

    @Column(name = "client_secret", nullable = false, length = 512)
    private String clientSecret;

    @Column(name = "grant_id", nullable = false, length = 128)
    private String grantId;
}
