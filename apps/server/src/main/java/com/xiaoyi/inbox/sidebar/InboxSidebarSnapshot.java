package com.xiaoyi.inbox.sidebar;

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

@Entity(name = "xy_inbox_sidebar_snapshot")
@Table(
    name = "xy_inbox_sidebar_snapshot",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_inbox_sidebar_snapshot_tenant_conversation", columnNames = {"tenant_id", "conversation_key"})
    },
    indexes = {
        @Index(name = "idx_inbox_sidebar_snapshot_tenant_customer", columnList = "tenant_id,customer_key"),
        @Index(name = "idx_inbox_sidebar_snapshot_tenant_expires", columnList = "tenant_id,expires_at")
    }
)
@Getter
@Setter
public class InboxSidebarSnapshot extends BaseModel {
    @Column(name = "conversation_key", nullable = false, length = 160)
    private String conversationKey;

    @Column(name = "customer_key", nullable = false, length = 160)
    private String customerKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_state", nullable = false, length = 20)
    private InboxSidebarClaimState claimState = InboxSidebarClaimState.UNCLAIMED;

    @Column(name = "insight_revision_key", length = 128)
    private String insightRevisionKey;

    @Column(name = "suggestion_revision_key", length = 128)
    private String suggestionRevisionKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "insight_status", nullable = false, length = 20)
    private InboxSidebarInsightState insightStatus = InboxSidebarInsightState.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "suggestion_status", nullable = false, length = 20)
    private InboxSidebarSuggestedRepliesState suggestionStatus = InboxSidebarSuggestedRepliesState.HIDDEN;

    @Column(name = "insight_json", columnDefinition = "TEXT")
    private String insightJson;

    @Column(name = "suggested_replies_json", columnDefinition = "TEXT")
    private String suggestedRepliesJson;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "generated_at")
    private Long generatedAt;

    @Column(name = "last_triggered_at")
    private Long lastTriggeredAt;

    @Column(name = "expires_at")
    private Long expiresAt;

    @Column(name = "insight_refresh_owner", length = 80)
    private String insightRefreshOwner;

    @Column(name = "insight_refresh_lease_until")
    private Long insightRefreshLeaseUntil;

    @Column(name = "suggestion_refresh_owner", length = 80)
    private String suggestionRefreshOwner;

    @Column(name = "suggestion_refresh_lease_until")
    private Long suggestionRefreshLeaseUntil;
}
