package com.xiaoyi.youzan.config;

import io.micronaut.context.annotation.ConfigurationProperties;

@ConfigurationProperties("youzan")
public class YouzanProperties {
    private String authUrl = "https://open.youzanyun.com/auth/token";
    private String apiBaseUrl = "https://open.youzanyun.com/api";
    private int connectTimeoutSeconds = 10;
    private int readTimeoutSeconds = 30;

    public String getAuthUrl() {
        return authUrl;
    }

    public void setAuthUrl(String authUrl) {
        this.authUrl = authUrl;
    }

    public String getApiBaseUrl() {
        return apiBaseUrl;
    }

    public void setApiBaseUrl(String apiBaseUrl) {
        this.apiBaseUrl = apiBaseUrl;
    }

    public int getConnectTimeoutSeconds() {
        return connectTimeoutSeconds;
    }

    public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
        this.connectTimeoutSeconds = connectTimeoutSeconds;
    }

    public int getReadTimeoutSeconds() {
        return readTimeoutSeconds;
    }

    public void setReadTimeoutSeconds(int readTimeoutSeconds) {
        this.readTimeoutSeconds = readTimeoutSeconds;
    }
}
