package com.xiaoyi.auth.config;

import io.micronaut.context.annotation.ConfigurationProperties;

@ConfigurationProperties("auth.default-admin")
public class DefaultAdminProperties {
    private boolean enabled = true;
    private String username = "admin";
    private String password = "change_me";
    private String nickname = "Super Admin";
    private String role = "super_admin";
    private String status = "active";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
