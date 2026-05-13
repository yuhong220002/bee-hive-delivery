package com.xiaoyi.inbox.dto;

import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record InboxCustomerProfileResponse(
    String id,
    String customerKey,
    String displayName,
    String phone,
    String wechatId,
    String avatar,
    String tagsJson,
    String level,
    String mood,
    String intent,
    String stage,
    String status,
    Long lastSyncedAt
) {
    public static InboxCustomerProfileResponse from(InboxCustomerProfile entity) {
        return new InboxCustomerProfileResponse(
            entity.getId(),
            entity.getCustomerKey(),
            entity.getDisplayName(),
            entity.getPhone(),
            entity.getWechatId(),
            entity.getAvatar(),
            entity.getTagsJson(),
            entity.getLevel(),
            entity.getMood(),
            entity.getIntent(),
            entity.getStage(),
            entity.getStatus(),
            entity.getLastSyncedAt()
        );
    }
}
