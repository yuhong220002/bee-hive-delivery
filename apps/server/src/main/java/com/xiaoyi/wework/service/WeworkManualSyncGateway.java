package com.xiaoyi.wework.service;

import com.xiaoyi.wework.entity.WeworkConfig;

import java.time.LocalDateTime;
import java.util.List;

public interface WeworkManualSyncGateway {
    List<ContactPayload> fetchContacts(WeworkConfig config);

    List<TagPayload> fetchTags(WeworkConfig config);

    record ContactPayload(String externalUserid, LocalDateTime sourceUpdatedAt, String payloadJson) {
    }

    record TagPayload(String tagType, String sourceTagId, String groupId, String payloadJson) {
    }
}
