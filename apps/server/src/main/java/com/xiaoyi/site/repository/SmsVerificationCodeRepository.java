package com.xiaoyi.site.repository;

import com.xiaoyi.site.entity.SmsVerificationCode;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SmsVerificationCodeRepository extends GenericRepository<SmsVerificationCode, String> {
    SmsVerificationCode save(SmsVerificationCode entity);
    SmsVerificationCode update(SmsVerificationCode entity);
    List<SmsVerificationCode> findByPhoneAndUsedFalseOrderByCreatedTimeDesc(String phone);
    List<SmsVerificationCode> findByPhoneOrderByCreatedTimeDesc(String phone);
    int countByPhoneAndCreatedTimeAfter(String phone, LocalDateTime since);
    int countBySourceIdAndCreatedTimeAfter(String sourceId, LocalDateTime since);
    List<SmsVerificationCode> findBySourceIdAndCreatedTimeAfter(String sourceId, LocalDateTime since);
}
