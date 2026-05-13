package com.xiaoyi.chat.entity;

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

@Entity(name = "xy_chat_message")
@Table(
    name = "xy_chat_message",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uniq_chat_message_tenant_provider_message",
            columnNames = {"tenant_id", "provider", "provider_message_id"}
        )
    },
    indexes = {
        @Index(name = "idx_chat_message_tenant_conversation_occurred", columnList = "tenant_id,conversation_key,occurred_at"),
        @Index(name = "idx_chat_message_tenant_customer_occurred", columnList = "tenant_id,customer_key,occurred_at"),
        @Index(name = "idx_chat_message_tenant_raw_event", columnList = "tenant_id,raw_event_id")
    }
)
@Getter
@Setter
public class ChatMessage extends BaseModel {
    @Column(name = "provider", nullable = false, length = 20)
    private String provider;

    @Column(name = "provider_message_id", length = 128)
    private String providerMessageId;

    @Column(name = "conversation_key", nullable = false, length = 160)
    private String conversationKey;

    @Column(name = "customer_key", length = 160)
    private String customerKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 20)
    private ChatMessageDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(name = "sender_role", nullable = false, length = 20)
    private ChatSenderRole senderRole;

    @Column(name = "sender_name", length = 200)
    private String senderName;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 20)
    private ChatMessageType messageType;

    @Column(name = "text_content", columnDefinition = "TEXT")
    private String textContent;

    @Column(name = "structured_content_json", columnDefinition = "TEXT")
    private String structuredContentJson;

    @Column(name = "media_json", columnDefinition = "TEXT")
    private String mediaJson;

    @Column(name = "source_code", length = 32)
    private String sourceCode;

    @Column(name = "occurred_at", nullable = false)
    private Long occurredAt;

    @Column(name = "recalled", nullable = false)
    private Boolean recalled = false;

    @Column(name = "recalled_target_provider_message_id", length = 128)
    private String recalledTargetProviderMessageId;

    @Column(name = "raw_event_id", length = 26)
    private String rawEventId;
}
