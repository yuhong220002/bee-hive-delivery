package com.xiaoyi.site.service;

import com.xiaoyi.site.entity.PartnerApplication;
import com.xiaoyi.site.repository.PartnerApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PartnerApplicationServiceTest {

    @Mock
    private PartnerApplicationRepository repository;

    private PartnerApplicationService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new PartnerApplicationService(repository);
    }

    @Test
    void submit_shouldSaveWhenValid() {
        when(repository.save(any(PartnerApplication.class))).thenAnswer(i -> i.getArgument(0));
        service.submit("企业A", "张三", "13800138000", "有私域渠道");
        verify(repository).save(any(PartnerApplication.class));
    }

    @Test
    void submit_shouldThrowWhenCompanyMissing() {
        assertThrows(IllegalArgumentException.class, () -> service.submit("", "张三", "13800138000", ""));
    }

    @Test
    void submit_shouldThrowWhenContactMissing() {
        assertThrows(IllegalArgumentException.class, () -> service.submit("企业A", "", "13800138000", ""));
    }

    @Test
    void submit_shouldThrowWhenPhoneInvalid() {
        assertThrows(IllegalArgumentException.class, () -> service.submit("企业A", "张三", "1234", ""));
    }
}
