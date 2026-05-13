package com.xiaoyi.site.entity;

import com.github.f4b6a3.ulid.UlidCreator;
import io.micronaut.data.annotation.DateCreated;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity(name = "xy_sms_verification_code")
@Getter
@Setter
public class SmsVerificationCode {

    @Id
    private String id;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "code", nullable = false, length = 10)
    private String code;

    @Column(name = "source_id", length = 64)
    private String sourceId;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used", nullable = false)
    private boolean used = false;

    @DateCreated
    @Column(name = "created_time", nullable = false)
    private LocalDateTime createdTime;

    @PrePersist
    protected void onCreate() {
        if (id == null) id = UlidCreator.getUlid().toString();
        if (createdTime == null) createdTime = LocalDateTime.now();
    }
}
