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

@Entity(name = "xy_inbox_conversation")
@Table(
    name = "xy_inbox_conversation",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_inbox_conversation_tenant_key", columnNames = {"tenant_id", "conversation_key"})
    },
    indexes = {
        @Index(name = "idx_inbox_conversation_tenant_queue_time", columnList = "tenant_id,queue_type,last_message_at"),
        @Index(name = "idx_inbox_conversation_tenant_service_pin_time", columnList = "tenant_id,service_mode,pinned,last_message_at")
    }
)
@Getter
@Setter
public class InboxConversation extends BaseModel {
    @Column(name = "conversation_key", nullable = false, length = 160)
    private String conversationKey;

    @Column(name = "customer_key", length = 160)
    private String customerKey;

    @Column(name = "chat_id", length = 128)
    private String chatId;

    @Column(name = "bot_id", length = 128)
    private String botId;

    @Enumerated(EnumType.STRING)
    @Column(name = "conversation_type", nullable = false, length = 20)
    private InboxConversationType conversationType = InboxConversationType.PRIVATE;

    @Column(name = "title", length = 200)
    private String title;

    @Column(name = "subtitle", length = 500)
    private String subtitle;

    @Column(name = "avatar", length = 500)
    private String avatar;

    @Column(name = "last_message_id", length = 26)
    private String lastMessageId;

    @Column(name = "last_message_at")
    private Long lastMessageAt;

    @Column(name = "last_message_preview", length = 500)
    private String lastMessagePreview;

    @Column(name = "unread_count", nullable = false)
    private Integer unreadCount = 0;

    @Column(name = "pinned", nullable = false)
    private Boolean pinned = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "service_mode", nullable = false, length = 20)
    private InboxServiceMode serviceMode = InboxServiceMode.AI;

    @Enumerated(EnumType.STRING)
    @Column(name = "queue_type", nullable = false, length = 20)
    private InboxQueueType queueType = InboxQueueType.AI_QUEUE;

    @Column(name = "risk_flags_json", columnDefinition = "TEXT")
    private String riskFlagsJson;

    @Column(name = "intent_flags_json", columnDefinition = "TEXT")
    private String intentFlagsJson;

    @Column(name = "assigned_agent_id", length = 100)
    private String assignedAgentId;

    @Column(name = "manual_takeover_until")
    private Long manualTakeoverUntil;

    @Column(name = "projection_updated_at", nullable = false)
    private Long projectionUpdatedAt;
}
