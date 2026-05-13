package com.xiaoyi.customertag.dto;

import com.xiaoyi.customertag.entity.CustomerTagGroup;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public class CustomerTagGroupResponse {
    private String id;
    private String name;
    private String code;
    private String description;
    private boolean enabled;
    private Integer sort;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;

    public static CustomerTagGroupResponse from(CustomerTagGroup group) {
        CustomerTagGroupResponse response = new CustomerTagGroupResponse();
        response.setId(group.getId());
        response.setName(group.getName());
        response.setCode(group.getCode());
        response.setDescription(group.getDescription());
        response.setEnabled(group.isEnabled());
        response.setSort(group.getSort());
        response.setCreatedTime(group.getCreatedTime());
        response.setUpdatedTime(group.getUpdatedTime());
        return response;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
    public LocalDateTime getCreatedTime() { return createdTime; }
    public void setCreatedTime(LocalDateTime createdTime) { this.createdTime = createdTime; }
    public LocalDateTime getUpdatedTime() { return updatedTime; }
    public void setUpdatedTime(LocalDateTime updatedTime) { this.updatedTime = updatedTime; }
}
