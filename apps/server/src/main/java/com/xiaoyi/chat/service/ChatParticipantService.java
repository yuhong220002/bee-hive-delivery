package com.xiaoyi.chat.service;

import com.xiaoyi.chat.entity.ChatParticipant;
import com.xiaoyi.chat.repository.ChatParticipantRepository;
import com.xiaoyi.common.tenant.TenantContextAccessor;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class ChatParticipantService {
    private final ChatParticipantRepository chatParticipantRepository;
    private final TenantContextAccessor tenantContextAccessor;

    public ChatParticipant upsertParticipant(UpsertChatParticipantCommand command) {
        String tenantId = tenantContextAccessor.getRequiredTenantId();
        ChatParticipant participant = chatParticipantRepository
            .findByCustomerKeyAndTenantId(command.customerKey(), tenantId)
            .orElseGet(ChatParticipant::new);

        participant.setCustomerKey(command.customerKey());
        participant.setExternalUserId(command.externalUserId());
        participant.setChatExternalUserId(command.chatExternalUserId());
        participant.setContactId(command.contactId());
        participant.setDisplayName(command.displayName());
        participant.setAvatar(command.avatar());
        participant.setContactType(command.contactType());
        participant.setIsCoworker(command.isCoworker());
        participant.setLastSeenAt(command.lastSeenAt());
        return participant.getId() == null
            ? chatParticipantRepository.save(participant)
            : chatParticipantRepository.update(participant);
    }

    public record UpsertChatParticipantCommand(
        String customerKey,
        String externalUserId,
        String chatExternalUserId,
        String contactId,
        String displayName,
        String avatar,
        String contactType,
        Boolean isCoworker,
        Long lastSeenAt
    ) {
    }
}
