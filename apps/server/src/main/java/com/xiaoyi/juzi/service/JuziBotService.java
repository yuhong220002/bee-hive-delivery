package com.xiaoyi.juzi.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.juzi.entity.JuziBot;
import com.xiaoyi.juzi.exception.JuziBotNotFoundException;
import com.xiaoyi.juzi.repository.JuziBotRepository;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Singleton
@RequiredArgsConstructor
public class JuziBotService {
    private final JuziBotRepository juziBotRepository;
    private final TenantContextAccessor tenantContextAccessor;

    @Transactional
    public JuziBot autoDetectOrCreateBotWithToken(String imBotId, String apiToken, String botName) {
        String tenantId = tenantContextAccessor.getTenantIdOrSystem();
        Optional<JuziBot> existing = juziBotRepository.findByTenantIdAndImBotId(tenantId, imBotId);
        if (existing.isPresent()) {
            JuziBot bot = existing.get();
            if (apiToken != null && !apiToken.isBlank()) {
                bot.setStatus(JuziBot.BotStatus.ACTIVE);
            }
            if (botName != null && !botName.isBlank()) {
                bot.setBotName(botName.trim());
            }
            if (bot.getUserId() == null || bot.getUserId().isBlank()) {
                bot.setUserId(imBotId);
            }
            bot.recordActivity();
            return juziBotRepository.update(bot);
        }

        JuziBot bot = new JuziBot();
        bot.setUserId(imBotId);
        bot.setUserName(botName);
        bot.setImBotId(imBotId);
        bot.setBotName(botName != null && !botName.isBlank() ? botName.trim() : "自动检测机器人");
        bot.setStatus(apiToken == null || apiToken.isBlank() ? JuziBot.BotStatus.PENDING : JuziBot.BotStatus.ACTIVE);
        bot.setFirstDetectedAt(LocalDateTime.now());
        bot.setLastActivityAt(LocalDateTime.now());
        bot.setMessageCount(1L);
        if (juziBotRepository.countByTenantId(tenantId) == 0) {
            bot.setIsDefault(true);
        }
        JuziBot saved = juziBotRepository.save(bot);
        return saved;
    }

    public Optional<JuziBot> getDefaultBot(String tenantId) {
        return juziBotRepository.findByTenantIdAndIsDefaultTrue(tenantId);
    }

    public List<JuziBot> getAvailableBots(String tenantId) {
        return juziBotRepository.findAvailableBotsByTenantId(tenantId);
    }

    @Transactional
    public JuziBot configureBot(String botId, String userId, String userName, String botName, String remark) {
        JuziBot bot = juziBotRepository.findById(botId)
            .orElseThrow(() -> new JuziBotNotFoundException("机器人不存在"));
        if (userId != null && !userId.isBlank()) {
            bot.setUserId(userId.trim());
        }
        if (userName != null && !userName.isBlank()) {
            bot.setUserName(userName.trim());
        }
        if (botName != null && !botName.isBlank()) {
            bot.setBotName(botName.trim());
        }
        if (remark != null) {
            bot.setRemark(remark.trim());
        }
        return juziBotRepository.update(bot);
    }

    @Transactional
    public void setDefaultBot(String botId, String tenantId) {
        for (JuziBot bot : juziBotRepository.findByTenantId(tenantId)) {
            bot.setIsDefault(bot.getId().equals(botId));
            juziBotRepository.update(bot);
        }
    }

    public List<JuziBot> getAllBots(String tenantId) {
        return juziBotRepository.findByTenantId(tenantId);
    }

    @Transactional
    public void deleteBot(String botId) {
        juziBotRepository.deleteById(botId);
    }

    @Transactional
    public void updateBotStatus(String botId, JuziBot.BotStatus status) {
        JuziBot bot = juziBotRepository.findById(botId)
            .orElseThrow(() -> new JuziBotNotFoundException("机器人不存在"));
        bot.setStatus(status);
        juziBotRepository.update(bot);
    }

}
