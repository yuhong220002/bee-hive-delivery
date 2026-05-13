package com.xiaoyi.platformconfig.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
    name = "xy_platform_config",
    uniqueConstraints = @UniqueConstraint(
        name = "uniq_platform_config_tenant_module_code",
        columnNames = {"tenant_id", "module_code", "config_code"}
    ),
    indexes = {
        @Index(name = "idx_platform_config_tenant_module", columnList = "tenant_id,module_code")
    }
)
@Getter
@Setter
public class PlatformConfig extends BaseModel {

    @Column(name = "module_code", nullable = false, length = 64)
    private String moduleCode;

    @Column(name = "module_name", nullable = false, length = 128)
    private String moduleName;

    @Column(name = "config_code", nullable = false, length = 64)
    private String configCode;

    @Column(name = "config_name", nullable = false, length = 128)
    private String configName;

    @Column(name = "config_value", columnDefinition = "text")
    private String configValue;

    @Column(name = "description", length = 512)
    private String description;
}
