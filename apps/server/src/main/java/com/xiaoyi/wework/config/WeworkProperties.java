package com.xiaoyi.wework.config;

import io.micronaut.context.annotation.ConfigurationProperties;

@ConfigurationProperties("wework")
public class WeworkProperties {
    private String baseUrl;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }
}
