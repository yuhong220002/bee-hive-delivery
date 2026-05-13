package com.xiaoyi.site.entity;

import com.github.f4b6a3.ulid.UlidCreator;
import io.micronaut.data.annotation.DateCreated;
import io.micronaut.data.annotation.DateUpdated;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity(name = "xy_partner_application")
@Getter
@Setter
public class PartnerApplication {

    @Id
    private String id;

    @Column(name = "company", nullable = false, length = 128)
    private String company;

    @Column(name = "contact", nullable = false, length = 64)
    private String contact;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "resource", length = 500)
    private String resource;

    @DateCreated
    @Column(name = "created_time", nullable = false)
    private LocalDateTime createdTime;

    @DateUpdated
    @Column(name = "updated_time", nullable = false)
    private LocalDateTime updatedTime;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (id == null) {
            id = UlidCreator.getUlid().toString();
        }
        if (createdTime == null) {
            createdTime = now;
        }
        if (updatedTime == null) {
            updatedTime = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedTime = LocalDateTime.now();
    }
}
