package com.xiaoyi.customertag.dto;

import com.xiaoyi.customertag.entity.CustomerTag;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public class CustomerTagResponse {
    private String id;
    private String groupId;
    private String sourceType;
    private String name;
    private String code;
    private String description;
    private String color;
    private boolean enabled;
    private Integer sort;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;

    public static CustomerTagResponse from(CustomerTag tag) {
        CustomerTagResponse response = new CustomerTagResponse();
        response.setId(tag.getId());
        response.setGroupId(tag.getGroupId());
        response.setSourceType(tag.getSourceType());
        response.setName(tag.getName());
        response.setCode(tag.getCode());
        response.setDescription(tag.getDescription());
        response.setColor(tag.getColor());
        response.setEnabled(tag.isEnabled());
        response.setSort(tag.getSort());
        response.setCreatedTime(tag.getCreatedTime());
        response.setUpdatedTime(tag.getUpdatedTime());
        return response;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
    public LocalDateTime getCreatedTime() { return createdTime; }
    public void setCreatedTime(LocalDateTime createdTime) { this.createdTime = createdTime; }
    public LocalDateTime getUpdatedTime() { return updatedTime; }
    public void setUpdatedTime(LocalDateTime updatedTime) { this.updatedTime = updatedTime; }
}
