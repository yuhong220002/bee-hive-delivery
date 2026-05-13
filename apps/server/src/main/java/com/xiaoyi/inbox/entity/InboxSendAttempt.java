package com.xiaoyi.inbox.entity;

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

@Entity(name = "xy_inbox_send_attempt")
@Table(
    name = "xy_inbox_send_attempt",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uniq_inbox_send_attempt_tenant_conversation_key",
            columnNames = {"tenant_id", "conversation_key", "idempotency_key"}
        ),
        @UniqueConstraint(
            name = "uniq_inbox_send_attempt_tenant_provider_request",
            columnNames = {"tenant_id", "provider_request_id"}
        )
    },
    indexes = {
        @Index(name = "idx_inbox_send_attempt_tenant_conversation_created", columnList = "tenant_id,conversation_key,created_time"),
        @Index(name = "idx_inbox_send_attempt_tenant_status_created", columnList = "tenant_id,status,created_time")
    }
)
@Getter
@Setter
public class InboxSendAttempt extends BaseModel {
    @Column(name = "conversation_key", nullable = false, length = 160)
    private String conversationKey;

    @Column(name = "customer_key", length = 160)
    private String customerKey;

    @Column(name = "operator_id", nullable = false, length = 100)
    private String operatorId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "text_content", nullable = false, columnDefinition = "TEXT")
    private String textContent;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private InboxSendAttemptStatus status;

    @Column(name = "provider_request_id", length = 128)
    private String providerRequestId;

    @Column(name = "provider_message_id", length = 128)
    private String providerMessageId;

    @Column(name = "chat_message_id", length = 26)
    private String chatMessageId;

    @Column(name = "failure_code", length = 64)
    private String failureCode;

    @Column(name = "failure_message", length = 500)
    private String failureMessage;

    @Column(name = "accepted_at")
    private Long acceptedAt;

    @Column(name = "sent_at")
    private Long sentAt;
}
