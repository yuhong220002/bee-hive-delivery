package com.xiaoyi.user.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_user")
@jakarta.persistence.Table(uniqueConstraints = {
    @jakarta.persistence.UniqueConstraint(name = "uniq_user_tenant_username", columnNames = {"tenant_id", "username"}),
    @jakarta.persistence.UniqueConstraint(name = "uniq_user_phone", columnNames = {"phone"})
})
@Getter
@Setter
public class User extends BaseModel {

    @Column(name = "username", nullable = false, length = 64)
    private String username;

    @Column(name = "password", nullable = false, length = 100)
    private String password;

    @Column(name = "nickname", length = 64)
    private String nickname;

    @Column(name = "role_id", length = 64)
    private String roleId;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "status", length = 32)
    private String status = "active";

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "active_token_id", length = 36)
    private String activeTokenId;
}
