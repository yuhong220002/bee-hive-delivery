package com.xiaoyi.customertag.dto;

import com.xiaoyi.customertag.entity.CustomerTagHistory;
import com.xiaoyi.customertag.enums.CustomerTagHistoryOperation;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public class CustomerTagHistoryResponse {
    private String id;
    private String assetId;
    private String tagId;
    private CustomerTagHistoryOperation operation;
    private String actorId;
    private String reason;
    private LocalDateTime createdTime;

    public static CustomerTagHistoryResponse from(CustomerTagHistory history) {
        CustomerTagHistoryResponse response = new CustomerTagHistoryResponse();
        response.setId(history.getId());
        response.setAssetId(history.getAssetId());
        response.setTagId(history.getTagId());
        response.setOperation(history.getOperation());
        response.setActorId(history.getActorId());
        response.setReason(history.getReason());
        response.setCreatedTime(history.getCreatedTime());
        return response;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }
    public String getTagId() { return tagId; }
    public void setTagId(String tagId) { this.tagId = tagId; }
    public CustomerTagHistoryOperation getOperation() { return operation; }
    public void setOperation(CustomerTagHistoryOperation operation) { this.operation = operation; }
    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public LocalDateTime getCreatedTime() { return createdTime; }
    public void setCreatedTime(LocalDateTime createdTime) { this.createdTime = createdTime; }
}
