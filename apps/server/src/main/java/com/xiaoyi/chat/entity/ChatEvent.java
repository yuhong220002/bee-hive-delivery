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

@Entity(name = "xy_chat_event")
@Table(
    name = "xy_chat_event",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uniq_chat_event_tenant_provider_event",
            columnNames = {"tenant_id", "provider", "provider_event_id"}
        )
    },
    indexes = {
        @Index(name = "idx_chat_event_tenant_chat_occurred", columnList = "tenant_id,chat_id,occurred_at"),
        @Index(name = "idx_chat_event_tenant_processing_received", columnList = "tenant_id,processing_status,received_at")
    }
)
@Getter
@Setter
public class ChatEvent extends BaseModel {
    @Column(name = "provider", nullable = false, length = 20)
    private String provider;

    @Column(name = "provider_event_id", nullable = false, length = 128)
    private String providerEventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_category", nullable = false, length = 20)
    private ChatEventCategory eventCategory;

    @Column(name = "event_type", length = 50)
    private String eventType;

    @Column(name = "chat_id", length = 128)
    private String chatId;

    @Column(name = "bot_id", length = 128)
    private String botId;

    @Column(name = "contact_id", length = 128)
    private String contactId;

    @Column(name = "external_user_id", length = 128)
    private String externalUserId;

    @Column(name = "chat_external_user_id", length = 128)
    private String chatExternalUserId;

    @Column(name = "room_id", length = 128)
    private String roomId;

    @Column(name = "room_wecom_chat_id", length = 128)
    private String roomWecomChatId;

    @Column(name = "occurred_at")
    private Long occurredAt;

    @Column(name = "received_at", nullable = false)
    private Long receivedAt;

    @Column(name = "payload_json", columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "dedupe_key", length = 256)
    private String dedupeKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false, length = 20)
    private ChatEventProcessingStatus processingStatus = ChatEventProcessingStatus.RECEIVED;
}
