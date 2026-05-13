package com.xiaoyi.site.controller;

import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.site.dto.PartnerApplyRequest;
import com.xiaoyi.site.service.PartnerApplicationService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

class PartnerApplicationControllerTest {

    @Mock
    private PartnerApplicationService partnerApplicationService;

    private PartnerApplicationController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new PartnerApplicationController(partnerApplicationService);
    }

    @Test
    void apply_shouldReturn200WhenSuccess() {
        PartnerApplyRequest request = new PartnerApplyRequest("企业A", "张三", "13800138000", "有渠道");
        HttpResponse<ApiResponse<Void>> resp = controller.apply(request);

        assertEquals(HttpStatus.OK, resp.status());
        assertEquals(0, resp.body().getCode());
        verify(partnerApplicationService).submit("企业A", "张三", "13800138000", "有渠道");
    }

    @Test
    void apply_shouldReturn400WhenValidationFailed() {
        doThrow(new IllegalArgumentException("请输入正确手机号"))
            .when(partnerApplicationService)
            .submit("企业A", "张三", "1234", "有渠道");

        PartnerApplyRequest request = new PartnerApplyRequest("企业A", "张三", "1234", "有渠道");
        HttpResponse<ApiResponse<Void>> resp = controller.apply(request);

        assertEquals(HttpStatus.BAD_REQUEST, resp.status());
        assertEquals(400, resp.body().getCode());
        assertEquals("请输入正确手机号", resp.body().getMessage());
    }
}
