package com.xiaoyi.site.service;

import com.xiaoyi.common.tenant.TenantContextAccessor;
import com.xiaoyi.site.entity.SmsVerificationCode;
import com.xiaoyi.site.repository.SmsVerificationCodeRepository;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Singleton
@Slf4j
public class SmsService {

    private static final int EXPIRES_MINUTES = 5;
    private static final int COOLDOWN_SECONDS = 60;
    private static final int DAILY_LIMIT = 10;
    private static final int SOURCE_WINDOW_SECONDS = 60;
    private static final int SOURCE_WINDOW_MAX_REQUESTS = 5;
    private static final int SOURCE_WINDOW_MAX_DISTINCT_PHONES = 3;
    private static final int CODE_LENGTH = 6;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final SmsVerificationCodeRepository smsRepository;
    private final SmsConfigService smsConfigService;
    private final TencentSmsClient tencentSmsClient;
    private final TenantContextAccessor tenantContextAccessor;
    private final boolean dryRun;

    public SmsService(SmsVerificationCodeRepository smsRepository,
                      SmsConfigService smsConfigService,
                      TencentSmsClient tencentSmsClient,
                      TenantContextAccessor tenantContextAccessor,
                      @Value("${sms.dry-run:true}") boolean dryRun) {
        this.smsRepository = smsRepository;
        this.smsConfigService = smsConfigService;
        this.tencentSmsClient = tencentSmsClient;
        this.tenantContextAccessor = tenantContextAccessor;
        this.dryRun = dryRun;
    }

    public String sendCode(String phone, String sourceId) {
        if (sourceId != null && !sourceId.isBlank()) {
            LocalDateTime sourceWindowStart = LocalDateTime.now().minusSeconds(SOURCE_WINDOW_SECONDS);
            int sourceRecentCount = smsRepository.countBySourceIdAndCreatedTimeAfter(sourceId, sourceWindowStart);
            if (sourceRecentCount >= SOURCE_WINDOW_MAX_REQUESTS) {
                throw new IllegalStateException("请求过于频繁，请稍后再试");
            }

            List<SmsVerificationCode> sourceRecent =
                smsRepository.findBySourceIdAndCreatedTimeAfter(sourceId, sourceWindowStart);
            long distinctPhones = sourceRecent.stream()
                .map(SmsVerificationCode::getPhone)
                .filter(Objects::nonNull)
                .distinct()
                .count();
            if (distinctPhones >= SOURCE_WINDOW_MAX_DISTINCT_PHONES) {
                throw new IllegalStateException("请求过于频繁，请稍后再试");
            }
        }

        // 1. Cooldown check: reject if sent within 60 seconds
        List<SmsVerificationCode> recent = smsRepository.findByPhoneOrderByCreatedTimeDesc(phone);
        if (!recent.isEmpty()) {
            LocalDateTime lastSent = recent.get(0).getCreatedTime();
            if (lastSent != null && lastSent.plusSeconds(COOLDOWN_SECONDS).isAfter(LocalDateTime.now())) {
                throw new IllegalStateException("发送过于频繁，请稍后再试");
            }
        }

        // 2. Daily limit check
        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();
        int todayCount = smsRepository.countByPhoneAndCreatedTimeAfter(phone, todayStart);
        if (todayCount >= DAILY_LIMIT) {
            throw new IllegalStateException("今日发送次数已达上限");
        }

        String code;
        if (dryRun) {
            code = "123456";
            log.info("[SMS-DRY-RUN] 发送验证码 -> phone={} code={}", maskPhone(phone), code);
        } else {
            code = String.format("%0" + CODE_LENGTH + "d", SECURE_RANDOM.nextInt(1_000_000));
            String tenantId = tenantContextAccessor.getTenantIdOrSystem();
            SmsConfigService.SmsConfig config = smsConfigService.getConfig(tenantId);
            tencentSmsClient.send(config, phone, List.of(code, String.valueOf(EXPIRES_MINUTES)));
        }

        SmsVerificationCode entity = new SmsVerificationCode();
        entity.setPhone(phone);
        entity.setCode(code);
        entity.setSourceId(sourceId);
        entity.setExpiresAt(LocalDateTime.now().plusMinutes(EXPIRES_MINUTES));
        entity.setUsed(false);
        smsRepository.save(entity);

        log.info("[SMS] 发送验证码 -> phone={} source={}", maskPhone(phone), sourceId);
        return code;
    }

    public boolean previewCode(String phone, String code) {
        List<SmsVerificationCode> records =
            smsRepository.findByPhoneAndUsedFalseOrderByCreatedTimeDesc(phone);

        if (records.isEmpty()) {
            return false;
        }

        SmsVerificationCode record = records.get(0);

        if (record.getExpiresAt().isBefore(LocalDateTime.now())) {
            return false;
        }

        if (!record.getCode().equals(code)) {
            return false;
        }

        return true;
    }

    public boolean consumeCode(String phone, String code) {
        List<SmsVerificationCode> records =
            smsRepository.findByPhoneAndUsedFalseOrderByCreatedTimeDesc(phone);

        if (records.isEmpty()) {
            return false;
        }

        SmsVerificationCode record = records.get(0);

        if (record.getExpiresAt().isBefore(LocalDateTime.now())) {
            return false;
        }

        if (!record.getCode().equals(code)) {
            return false;
        }

        record.setUsed(true);
        smsRepository.update(record);
        return true;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "***";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
