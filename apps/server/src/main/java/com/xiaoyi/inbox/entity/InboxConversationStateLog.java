package com.xiaoyi.inbox.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_inbox_conversation_state_log")
@Table(
    name = "xy_inbox_conversation_state_log",
    indexes = {
        @Index(name = "idx_inbox_state_log_tenant_conversation_created", columnList = "tenant_id,conversation_key,created_time")
    }
)
@Getter
@Setter
public class InboxConversationStateLog extends BaseModel {
    @Column(name = "conversation_key", nullable = false, length = 160)
    private String conversationKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 30)
    private InboxConversationActionType actionType;

    @Column(name = "before_state_json", columnDefinition = "TEXT")
    private String beforeStateJson;

    @Column(name = "after_state_json", columnDefinition = "TEXT")
    private String afterStateJson;

    @Column(name = "operator_id", length = 100)
    private String operatorId;

    @Column(name = "reason", length = 255)
    private String reason;
}
