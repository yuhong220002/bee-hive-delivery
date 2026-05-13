package com.xiaoyi.aiproduct;

import com.xiaoyi.aiproduct.controller.AiProductImportController;
import com.xiaoyi.aiproduct.dto.AiProductImportErrorResponse;
import com.xiaoyi.aiproduct.dto.AiProductImportResponse;
import com.xiaoyi.aiproduct.dto.AiProductImportSummaryResponse;
import com.xiaoyi.aiproduct.exception.AiProductImportException;
import com.xiaoyi.aiproduct.service.AiProductImportService;
import com.xiaoyi.common.model.ApiResponse;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.multipart.CompletedFileUpload;
import io.micronaut.security.authentication.Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class AiProductImportControllerTest {
    @Mock
    private AiProductImportService aiProductImportService;
    @Mock
    private CompletedFileUpload fileUpload;
    @Mock
    private Authentication authentication;

    private AiProductImportController controller;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        controller = new AiProductImportController(aiProductImportService);
    }

    @Test
    void importReturnsStructuredBadRequest() {
        AiProductImportResponse errorResponse = new AiProductImportResponse(
            List.of(),
            new AiProductImportSummaryResponse(1, 0, 1),
            List.of(new AiProductImportErrorResponse(2, "商品名称/商品链接", "商品名称和链接组合已存在"))
        );
        when(authentication.getAttributes()).thenReturn(Map.of("username", "alice"));
        when(authentication.getName()).thenReturn("user-1");
        when(aiProductImportService.importFile("tenant-a", "alice", fileUpload))
            .thenThrow(new AiProductImportException("导入文件校验失败", errorResponse));

        HttpResponse<ApiResponse<AiProductImportResponse>> response = controller.importProducts("tenant-a", fileUpload, authentication);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatus());
        assertEquals(400, response.body().getCode());
        assertEquals(1, response.body().getData().errors().size());
        assertEquals("商品名称和链接组合已存在", response.body().getData().errors().getFirst().message());
    }
}
