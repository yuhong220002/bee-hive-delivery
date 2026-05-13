package com.xiaoyi.juzi.dto;

import com.xiaoyi.juzi.entity.JuziWecomAccountBinding;
import com.xiaoyi.juzi.service.JuziManagedBotDirectoryService;
import com.xiaoyi.juzi.service.JuziWecomAccountBindingService;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDateTime;

@Serdeable
public record WecomAccountListItemResponse(
    String id,
    String name,
    String avatar,
    String alias,
    String onlineStatus,
    ManagedAccount managedAccount,
    String accountId,
    LocalDateTime boundAt,
    LocalDateTime lastActiveAt
) {
    public static WecomAccountListItemResponse from(JuziWecomAccountBindingService.DashboardAccount account) {
        JuziWecomAccountBinding binding = account.binding();
        JuziManagedBotDirectoryService.ManagedBot managedBot = account.managedBot();
        return new WecomAccountListItemResponse(
            binding.getId(),
            resolveName(binding, managedBot),
            managedBot == null ? null : managedBot.avatar(),
            resolveAlias(binding),
            resolveOnlineStatus(binding.getStatus(), managedBot),
            resolveManagedAccount(binding, managedBot),
            resolveAccountId(binding),
            binding.getCreatedTime(),
            binding.getUpdatedTime()
        );
    }

    private static String resolveName(JuziWecomAccountBinding binding, JuziManagedBotDirectoryService.ManagedBot managedBot) {
        if (binding.getBotNickName() != null && !binding.getBotNickName().isBlank()) {
            return binding.getBotNickName().trim();
        }
        if (binding.getRemark() != null && !binding.getRemark().isBlank()) {
            return binding.getRemark().trim();
        }
        if (managedBot != null && managedBot.nickName() != null && !managedBot.nickName().isBlank()) {
            return managedBot.nickName().trim();
        }
        if (binding.getBotWxId() != null && !binding.getBotWxId().isBlank()) {
            return binding.getBotWxId().trim();
        }
        if (binding.getWecomUserId() != null && !binding.getWecomUserId().isBlank()) {
            return binding.getWecomUserId().trim();
        }
        if (binding.getImBotId() != null && !binding.getImBotId().isBlank()) {
            return binding.getImBotId().trim();
        }
        return "未命名账号";
    }

    private static String resolveAlias(JuziWecomAccountBinding binding) {
        String accountId = resolveAccountId(binding);
        String name = resolveName(binding, null);
        if (accountId != null && !accountId.equals(name)) {
            return accountId;
        }
        return null;
    }

    private static String resolveOnlineStatus(
        JuziWecomAccountBinding.AccountStatus status,
        JuziManagedBotDirectoryService.ManagedBot managedBot
    ) {
        if (status != JuziWecomAccountBinding.AccountStatus.ACTIVE) {
            return "offline";
        }
        return managedBot != null && managedBot.online() ? "online" : "offline";
    }

    private static ManagedAccount resolveManagedAccount(
        JuziWecomAccountBinding binding,
        JuziManagedBotDirectoryService.ManagedBot managedBot
    ) {
        String name = managedBot != null ? normalize(managedBot.wxid()) : null;
        String userId = managedBot != null ? normalize(managedBot.weixin()) : null;
        if (name == null) {
            name = normalize(binding.getBotWxId());
        }
        if (userId == null) {
            userId = normalize(binding.getWecomUserId());
        }
        if (name == null && userId == null) {
            return null;
        }
        return new ManagedAccount(name != null ? name : userId, userId != null ? userId : name);
    }

    private static String resolveAccountId(JuziWecomAccountBinding binding) {
        return normalize(binding.getImBotId());
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    @Serdeable
    public record ManagedAccount(
        String name,
        String userId
    ) {
    }
}
