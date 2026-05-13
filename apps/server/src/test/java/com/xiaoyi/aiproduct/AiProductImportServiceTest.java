package com.xiaoyi.aiproduct;

import com.xiaoyi.aiproduct.dto.AiProductImportResponse;
import com.xiaoyi.aiproduct.entity.AiProduct;
import com.xiaoyi.aiproduct.exception.AiProductImportException;
import com.xiaoyi.aiproduct.service.AiProductImportService;
import com.xiaoyi.aiproduct.service.AiProductService;
import com.xiaoyi.audit.service.AuditService;
import io.micronaut.http.multipart.CompletedFileUpload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiProductImportServiceTest {
    @Mock
    private AiProductService aiProductService;
    @Mock
    private AuditService auditService;
    @Mock
    private CompletedFileUpload fileUpload;

    private AiProductImportService aiProductImportService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        aiProductImportService = new AiProductImportService(aiProductService, auditService);
    }

    @Test
    void importCsvShouldCreateProducts() throws Exception {
        when(fileUpload.getFilename()).thenReturn("products.csv");
        when(fileUpload.getBytes()).thenReturn(("""
            照片,商品名称,商品介绍,定价,价格红线,商品链接
            https://cdn.example.com/p1.jpg,精华液,补水保湿,299,199,https://example.com/p/1
            """).getBytes());
        when(aiProductService.existsDuplicate("tenant-a", "精华液", "https://example.com/p/1")).thenReturn(false);
        when(aiProductService.createImported(eq("tenant-a"), any(), isNull())).thenReturn(buildProduct());
        when(aiProductService.deserializeKeywords(null)).thenReturn(java.util.List.of());

        AiProductImportResponse response = aiProductImportService.importFile("tenant-a", fileUpload);

        assertEquals(1, response.items().size());
        assertEquals(1, response.summary().successRows());
        verify(auditService).record(eq("system"), eq("USER"), any(), eq("AI_PRODUCT_IMPORT"), eq("products.csv"), eq("SUCCESS"), eq(null), eq(null));
    }

    @Test
    void importCsvShouldFailWhenLinkInvalid() throws Exception {
        when(fileUpload.getFilename()).thenReturn("products.csv");
        when(fileUpload.getBytes()).thenReturn(("""
            照片,商品名称,商品介绍,定价,价格红线,商品链接
            bad-url,精华液,补水保湿,299,199,not-a-link
            """).getBytes());

        AiProductImportException ex = assertThrows(AiProductImportException.class, () -> aiProductImportService.importFile("tenant-a", fileUpload));

        assertEquals("导入文件校验失败", ex.getMessage());
        assertEquals(1, ex.getResponse().summary().failedRows());
        verify(aiProductService, never()).createImported(eq("tenant-a"), any(), any());
    }

    @Test
    void importCsvShouldFailWhenDuplicateExistsInDatabase() throws Exception {
        when(fileUpload.getFilename()).thenReturn("products.csv");
        when(fileUpload.getBytes()).thenReturn(("""
            照片,商品名称,商品介绍,定价,价格红线,商品链接
            https://cdn.example.com/p1.jpg,精华液,补水保湿,299,199,https://example.com/p/1
            """).getBytes());
        when(aiProductService.existsDuplicate("tenant-a", "精华液", "https://example.com/p/1")).thenReturn(true);

        AiProductImportException ex = assertThrows(AiProductImportException.class, () -> aiProductImportService.importFile("tenant-a", fileUpload));

        assertEquals("导入文件校验失败", ex.getMessage());
        assertEquals(1, ex.getResponse().errors().size());
        assertEquals("商品名称和链接组合已存在", ex.getResponse().errors().getFirst().message());
        verify(aiProductService, never()).createImported(eq("tenant-a"), any(), any());
    }

    @Test
    void importCsvShouldFailWhenAmountFormatInvalid() throws Exception {
        when(fileUpload.getFilename()).thenReturn("products.csv");
        when(fileUpload.getBytes()).thenReturn(("""
            照片,商品名称,商品介绍,定价,价格红线,商品链接
            https://cdn.example.com/p1.jpg,精华液,补水保湿,abc,199,https://example.com/p/1
            """).getBytes());

        AiProductImportException ex = assertThrows(AiProductImportException.class, () -> aiProductImportService.importFile("tenant-a", fileUpload));

        assertEquals("导入文件校验失败", ex.getMessage());
        assertEquals("定价格式不正确", ex.getResponse().errors().getFirst().message());
        verify(aiProductService, never()).createImported(eq("tenant-a"), any(), any());
    }

    @Test
    void importCsvShouldFailWhenHeaderMissing() throws Exception {
        when(fileUpload.getFilename()).thenReturn("products.csv");
        when(fileUpload.getBytes()).thenReturn(("""
            照片,商品名称,商品介绍,定价,价格红线
            https://cdn.example.com/p1.jpg,精华液,补水保湿,299,199
            """).getBytes());

        AiProductImportException ex = assertThrows(AiProductImportException.class, () -> aiProductImportService.importFile("tenant-a", fileUpload));

        assertEquals("导入文件缺少必填表头", ex.getMessage());
        assertEquals("商品链接", ex.getResponse().errors().getFirst().field());
    }

    @Test
    void importCsvShouldFailWhenNoDataRows() throws Exception {
        when(fileUpload.getFilename()).thenReturn("products.csv");
        when(fileUpload.getBytes()).thenReturn(("""
            照片,商品名称,商品介绍,定价,价格红线,商品链接
            """).getBytes());

        AiProductImportException ex = assertThrows(AiProductImportException.class, () -> aiProductImportService.importFile("tenant-a", fileUpload));

        assertEquals("导入文件不能为空", ex.getMessage());
    }

    @Test
    void importXlsxShouldFailWhenWorkbookCorrupted() throws Exception {
        when(fileUpload.getFilename()).thenReturn("products.xlsx");
        when(fileUpload.getBytes()).thenReturn("not-a-real-workbook".getBytes());

        AiProductImportException ex = assertThrows(AiProductImportException.class, () -> aiProductImportService.importFile("tenant-a", "alice", fileUpload));

        assertEquals("导入文件解析失败", ex.getMessage());
        verify(auditService).record(eq("alice"), eq("USER"), any(), eq("AI_PRODUCT_IMPORT"), eq("products.xlsx"), eq("FAILED"), eq("导入文件解析失败"), eq(null));
    }

    private AiProduct buildProduct() {
        AiProduct product = new AiProduct();
        product.setId("id-1");
        product.setName("精华液");
        product.setDescription("补水保湿");
        product.setPricingAmount(new BigDecimal("299"));
        product.setPriceRedlineAmount(new BigDecimal("199"));
        product.setProductLink("https://example.com/p/1");
        product.setCreatorName("alice");
        product.setUpdatedTime(LocalDateTime.of(2026, 4, 10, 10, 0));
        return product;
    }
}
