package com.xiaoyi.juzi.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_ai_message")
@Table(
    name = "xy_ai_message",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_ai_message_tenant_external_message", columnNames = {"tenant_id", "external_message_id"})
    },
    indexes = {
        @Index(name = "idx_ai_message_session_created", columnList = "tenant_id,session_id,created_time"),
        @Index(name = "idx_ai_message_external_id", columnList = "tenant_id,external_message_id"),
        @Index(name = "idx_ai_message_conversation_created", columnList = "tenant_id,conversation_id,created_time")
    }
)
@Getter
@Setter
public class AIMessage extends BaseModel {
    @Column(name = "conversation_id", nullable = false, length = 128)
    private String conversationId;

    @Column(name = "session_id", nullable = false, length = 128)
    private String sessionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private AIRole role;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "original_content", columnDefinition = "TEXT")
    private String originalContent;

    @Column(name = "processed_content", columnDefinition = "TEXT")
    private String processedContent;

    @Column(name = "timestamp")
    private Long timestamp;

    @Column(name = "message_type", length = 20)
    private String messageType;

    @Column(name = "response_time")
    private Double responseTime;

    @Column(name = "success")
    private Boolean success = true;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "external_message_id", length = 128)
    private String externalMessageId;

    @Column(name = "model_used", length = 100)
    private String modelUsed;

    @Column(name = "token_count")
    private Integer tokenCount;

    @Column(name = "confidence_score")
    private Double confidenceScore;

    public AIMessage() {
        this.timestamp = System.currentTimeMillis();
    }

    public AIMessage(String conversationId, String sessionId, AIRole role, String content) {
        this();
        this.conversationId = conversationId;
        this.sessionId = sessionId;
        this.role = role;
        this.content = content;
        this.originalContent = content;
    }

    public void markAsSuccess(Double newResponseTime) {
        success = true;
        responseTime = newResponseTime;
        errorMessage = null;
    }

    public void markAsFailed(String newErrorMessage, Double newResponseTime) {
        success = false;
        errorMessage = newErrorMessage;
        responseTime = newResponseTime;
    }

    public enum AIRole {
        USER,
        ASSISTANT,
        SYSTEM
    }
}
