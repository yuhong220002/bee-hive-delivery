package com.xiaoyi.wework.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
    name = "xy_wework_config",
    uniqueConstraints = @UniqueConstraint(name = "uniq_wework_config_tenant", columnNames = {"tenant_id"})
)
@Getter
@Setter
public class WeworkConfig extends BaseModel {
    @Column(name = "corp_id", nullable = false, length = 128)
    private String corpId;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "secret", nullable = false, length = 512)
    private String secret;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    @Column(name = "config_name", length = 255)
    private String configName;

    @Column(name = "remark", length = 1000)
    private String remark;
}
