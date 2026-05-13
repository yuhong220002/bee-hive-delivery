package com.xiaoyi.site.repository;

import com.xiaoyi.site.entity.PartnerApplication;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.repository.GenericRepository;

@Repository
public interface PartnerApplicationRepository extends GenericRepository<PartnerApplication, String> {
    PartnerApplication save(PartnerApplication application);
}
