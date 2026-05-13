package com.xiaoyi.inbox.entity;

import com.xiaoyi.common.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "xy_inbox_customer_profile")
@Table(
    name = "xy_inbox_customer_profile",
    uniqueConstraints = {
        @UniqueConstraint(name = "uniq_inbox_customer_profile_tenant_key", columnNames = {"tenant_id", "customer_key"})
    },
    indexes = {
        @Index(name = "idx_inbox_customer_profile_tenant_name", columnList = "tenant_id,display_name")
    }
)
@Getter
@Setter
public class InboxCustomerProfile extends BaseModel {
    @Column(name = "customer_key", nullable = false, length = 160)
    private String customerKey;

    @Column(name = "display_name", length = 200)
    private String displayName;

    @Column(name = "phone", length = 64)
    private String phone;

    @Column(name = "wechat_id", length = 100)
    private String wechatId;

    @Column(name = "avatar", length = 500)
    private String avatar;

    @Column(name = "tags_json", columnDefinition = "TEXT")
    private String tagsJson;

    @Column(name = "level", length = 50)
    private String level;

    @Column(name = "mood", length = 50)
    private String mood;

    @Column(name = "intent", length = 200)
    private String intent;

    @Column(name = "stage", length = 50)
    private String stage;

    @Column(name = "status", length = 50)
    private String status;

    @Column(name = "last_synced_at")
    private Long lastSyncedAt;
}
