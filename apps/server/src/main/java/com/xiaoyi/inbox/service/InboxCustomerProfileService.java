package com.xiaoyi.inbox.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.customertag.entity.CustomerTag;
import com.xiaoyi.customertag.service.CustomerTagBindingService;
import com.xiaoyi.inbox.entity.InboxCustomerProfile;
import com.xiaoyi.inbox.repository.InboxCustomerProfileRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Objects;

@Singleton
@RequiredArgsConstructor
public class InboxCustomerProfileService {
    private final InboxCustomerProfileRepository inboxCustomerProfileRepository;
    private final CustomerTagBindingService customerTagBindingService;
    private final TenantContextAccessor tenantContextAccessor;
    private final ObjectMapper objectMapper;

    public ProfileUpsertResult upsertFromParticipant(ChatParticipant participant) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        InboxCustomerProfile profile = inboxCustomerProfileRepository
            .findByCustomerKeyAndTenantId(participant.getCustomerKey(), tenantId)
            .orElseGet(InboxCustomerProfile::new);
        String previousVersion = profileVersionValue(profile);
        profile.setCustomerKey(participant.getCustomerKey());
        profile.setDisplayName(participant.getDisplayName());
        profile.setWechatId(firstNonBlank(participant.getChatExternalUserId(), participant.getExternalUserId(), participant.getContactId()));
        profile.setAvatar(participant.getAvatar());
        profile.setStatus(participant.getIsCoworker() ? "COWORKER" : "ACTIVE");
        profile.setTagsJson(resolveTagJson(participant.getCustomerKey()));
        profile.setLastSyncedAt(participant.getLastSeenAt());
        InboxCustomerProfile saved = profile.getId() == null ? inboxCustomerProfileRepository.save(profile) : inboxCustomerProfileRepository.update(profile);
        return new ProfileUpsertResult(saved, !Objects.equals(previousVersion, profileVersionValue(saved)));
    }

    public InboxCustomerProfile getByCustomerKey(String customerKey) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        return inboxCustomerProfileRepository.findByCustomerKeyAndTenantId(customerKey, tenantId).orElse(null);
    }

    private String resolveTagJson(String customerKey) {
        try {
            List<CustomerTag> tags = customerTagBindingService.listAssetTags(customerKey);
            List<String> tagNames = tags.stream().map(CustomerTag::getName).toList();
            return objectMapper.writeValueAsString(tagNames);
        } catch (Exception e) {
            return "[]";
        }
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private String profileVersionValue(InboxCustomerProfile profile) {
        if (profile == null) {
            return null;
        }
        return String.join("|",
            valueOrEmpty(profile.getTagsJson()),
            valueOrEmpty(profile.getStatus()),
            valueOrEmpty(profile.getLevel())
        );
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    public record ProfileUpsertResult(InboxCustomerProfile profile, boolean profileVersionChanged) {
    }
}
