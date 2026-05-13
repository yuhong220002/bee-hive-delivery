package com.xiaoyi.site.service;

import com.xiaoyi.site.entity.PartnerApplication;
import com.xiaoyi.site.repository.PartnerApplicationRepository;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class PartnerApplicationService {

    private final PartnerApplicationRepository partnerApplicationRepository;

    public void submit(String company, String contact, String phone, String resource) {
        if (company == null || company.isBlank()) {
            throw new IllegalArgumentException("请输入公司名称");
        }
        if (contact == null || contact.isBlank()) {
            throw new IllegalArgumentException("请输入联系人");
        }
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new IllegalArgumentException("请输入正确手机号");
        }

        PartnerApplication entity = new PartnerApplication();
        entity.setCompany(company.trim());
        entity.setContact(contact.trim());
        entity.setPhone(phone.trim());
        entity.setResource(resource == null ? null : resource.trim());
        partnerApplicationRepository.save(entity);
    }
}
