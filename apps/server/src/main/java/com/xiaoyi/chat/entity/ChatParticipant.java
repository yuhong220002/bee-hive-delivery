package com.xiaoyi.chat.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_chat_participant")
@Table(
    name = "xy_chat_participant",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_chat_participant_tenant_customer", columnNames = {"tenant_id", "customer_key"})
    },
    indexes = {
        @Index(name = "idx_chat_participant_tenant_external_user", columnList = "tenant_id,external_user_id"),
        @Index(name = "idx_chat_participant_tenant_contact", columnList = "tenant_id,contact_id")
    }
)
@Getter
@Setter
public class ChatParticipant extends BaseModel {
    @Column(name = "customer_key", nullable = false, length = 160)
    private String customerKey;

    @Column(name = "external_user_id", length = 128)
    private String externalUserId;

    @Column(name = "chat_external_user_id", length = 128)
    private String chatExternalUserId;

    @Column(name = "contact_id", length = 128)
    private String contactId;

    @Column(name = "display_name", length = 200)
    private String displayName;

    @Column(name = "avatar", length = 500)
    private String avatar;

    @Column(name = "contact_type", length = 50)
    private String contactType;

    @Column(name = "is_coworker", nullable = false)
    private Boolean isCoworker = false;

    @Column(name = "last_seen_at")
    private Long lastSeenAt;
}
