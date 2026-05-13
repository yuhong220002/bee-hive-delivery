package com.xiaoyi.aiproduct.service;

import com.xiaoyi.aiproduct.dto.AiProductImportErrorResponse;
import com.xiaoyi.aiproduct.dto.AiProductImportResponse;
import com.xiaoyi.aiproduct.dto.AiProductImportSummaryResponse;
import com.xiaoyi.aiproduct.dto.AiProductResponse;
import com.xiaoyi.aiproduct.dto.CreateAiProductRequest;
import com.xiaoyi.aiproduct.entity.AiProduct;
import com.xiaoyi.aiproduct.exception.AiProductConflictException;
import com.xiaoyi.aiproduct.exception.AiProductImportException;
import com.xiaoyi.audit.enums.AuditAction;
import com.xiaoyi.audit.service.AuditService;
import io.micronaut.http.multipart.CompletedFileUpload;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Singleton
public class AiProductImportService {
    private static final DateTimeFormatter DATE_FORMATTER = AiProductService.DATE_FORMATTER;
    private static final List<String> REQUIRED_HEADERS = List.of("商品名称", "商品介绍", "定价", "价格红线", "商品链接");

    private final AiProductService aiProductService;
    private final AuditService auditService;

    public AiProductImportService(AiProductService aiProductService, AuditService auditService) {
        this.aiProductService = aiProductService;
        this.auditService = auditService;
    }

    @Transactional
    public AiProductImportResponse importFile(String tenantId, CompletedFileUpload file) {
        return importFile(tenantId, null, file);
    }

    @Transactional
    public AiProductImportResponse importFile(String tenantId, String operatorName, CompletedFileUpload file) {
        if (file == null || file.getFilename() == null || file.getFilename().isBlank()) {
            throw invalidImport("导入文件不能为空", 0, List.of());
        }

        String filename = file.getFilename();
        try {
            List<RowData> rows = readRowsSafely(filename, file.getBytes());
            List<AiProductImportErrorResponse> errors = validateRows(tenantId, rows);
            if (!errors.isEmpty()) {
                throw invalidImport("导入文件校验失败", rows.size(), errors);
            }

            List<AiProductResponse> items = new ArrayList<>();
            for (RowData row : rows) {
                try {
                    AiProduct created = aiProductService.createImported(tenantId, row.request(), operatorName);
                    items.add(toResponse(created));
                } catch (AiProductConflictException e) {
                    throw invalidImport(
                        "导入文件校验失败",
                        rows.size(),
                        List.of(new AiProductImportErrorResponse(row.rowNumber(), "商品名称/商品链接", "商品名称和链接组合已存在"))
                    );
                }
            }
            auditService.record(resolveAuditActorId(operatorName), "USER", AuditAction.CREATE, "AI_PRODUCT_IMPORT", filename, "SUCCESS", null, null);
            return new AiProductImportResponse(
                items,
                new AiProductImportSummaryResponse(rows.size(), items.size(), 0),
                List.of()
            );
        } catch (AiProductImportException e) {
            auditService.record(resolveAuditActorId(operatorName), "USER", AuditAction.CREATE, "AI_PRODUCT_IMPORT", filename, "FAILED", e.getMessage(), null);
            throw e;
        } catch (IOException e) {
            AiProductImportException ex = invalidImport("导入文件解析失败", 0, List.of());
            auditService.record(resolveAuditActorId(operatorName), "USER", AuditAction.CREATE, "AI_PRODUCT_IMPORT", filename, "FAILED", ex.getMessage(), null);
            throw ex;
        }
    }

    private List<RowData> readRowsSafely(String filename, byte[] bytes) throws IOException {
        try {
            return readRows(filename, bytes);
        } catch (AiProductImportException e) {
            throw e;
        } catch (RuntimeException e) {
            throw invalidImport("导入文件解析失败", 0, List.of());
        }
    }

    private List<RowData> readRows(String filename, byte[] bytes) throws IOException {
        String lowerName = filename.toLowerCase(Locale.ROOT);
        if (lowerName.endsWith(".csv")) {
            return readCsv(bytes);
        }
        if (lowerName.endsWith(".xlsx") || lowerName.endsWith(".xls")) {
            return readWorkbook(bytes);
        }
        throw invalidImport("仅支持xlsx、xls、csv文件", 0, List.of());
    }

    private List<RowData> readCsv(byte[] bytes) throws IOException {
        try (Reader reader = new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setTrim(true).build().parse(reader)) {
            Map<String, Integer> headerMap = parser.getHeaderMap();
            validateRequiredHeaders(headerMap.keySet());
            List<RowData> rows = new ArrayList<>();
            int rowNumber = 1;
            for (CSVRecord record : parser) {
                rowNumber++;
                String pricing = readCsvValue(record, headerMap, "定价");
                String priceRedline = readCsvValue(record, headerMap, "价格红线");
                rows.add(new RowData(
                    rowNumber,
                    pricing,
                    priceRedline,
                    buildRequest(
                        readCsvValue(record, headerMap, "商品名称"),
                        readCsvValue(record, headerMap, "商品介绍"),
                        readCsvValue(record, headerMap, "照片"),
                        pricing,
                        priceRedline,
                        readCsvValue(record, headerMap, "商品链接")
                    )
                ));
            }
            if (rows.isEmpty()) {
                throw invalidImport("导入文件不能为空", 0, List.of());
            }
            return rows;
        }
    }

    private List<RowData> readWorkbook(byte[] bytes) throws IOException {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getNumberOfSheets() == 0 ? null : workbook.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) {
                throw invalidImport("导入文件不能为空", 0, List.of());
            }
            DataFormatter formatter = new DataFormatter();
            Map<String, Integer> headerMap = parseHeader(sheet.getRow(sheet.getFirstRowNum()), formatter);
            validateRequiredHeaders(headerMap.keySet());
            List<RowData> rows = new ArrayList<>();
            for (int index = sheet.getFirstRowNum() + 1; index <= sheet.getLastRowNum(); index++) {
                Row row = sheet.getRow(index);
                if (row == null || isBlankRow(row, formatter)) {
                    continue;
                }
                String pricing = readCell(row, headerMap.get("定价"), formatter);
                String priceRedline = readCell(row, headerMap.get("价格红线"), formatter);
                rows.add(new RowData(
                    index + 1,
                    pricing,
                    priceRedline,
                    buildRequest(
                        readCell(row, headerMap.get("商品名称"), formatter),
                        readCell(row, headerMap.get("商品介绍"), formatter),
                        readCell(row, headerMap.get("照片"), formatter),
                        pricing,
                        priceRedline,
                        readCell(row, headerMap.get("商品链接"), formatter)
                    )
                ));
            }
            if (rows.isEmpty()) {
                throw invalidImport("导入文件不能为空", 0, List.of());
            }
            return rows;
        }
    }

    private List<AiProductImportErrorResponse> validateRows(String tenantId, List<RowData> rows) {
        List<AiProductImportErrorResponse> errors = new ArrayList<>();
        Map<String, Integer> seenKeys = new HashMap<>();
        for (RowData row : rows) {
            CreateAiProductRequest request = row.request();
            collectFieldErrors(row.rowNumber(), row.pricingRaw(), row.priceRedlineRaw(), request, errors);
            if (!hasRowErrors(row.rowNumber(), errors)) {
                String key = request.name().trim() + "||" + request.productLink().trim();
                Integer previousRow = seenKeys.putIfAbsent(key, row.rowNumber());
                if (previousRow != null) {
                    errors.add(new AiProductImportErrorResponse(row.rowNumber(), "商品名称/商品链接", "与第" + previousRow + "行重复"));
                    continue;
                }
                if (aiProductService.existsDuplicate(tenantId, request.name().trim(), request.productLink().trim())) {
                    errors.add(new AiProductImportErrorResponse(row.rowNumber(), "商品名称/商品链接", "商品名称和链接组合已存在"));
                }
            }
        }
        return errors;
    }

    private void collectFieldErrors(
        int rowNumber,
        String pricingRaw,
        String priceRedlineRaw,
        CreateAiProductRequest request,
        List<AiProductImportErrorResponse> errors
    ) {
        validateRequired(rowNumber, "商品名称", request.name(), errors);
        validateRequired(rowNumber, "商品介绍", request.description(), errors);
        validateAmount(rowNumber, pricingRaw, request.pricingAmount(), "定价", errors);
        validateAmount(rowNumber, priceRedlineRaw, request.priceRedlineAmount(), "价格红线", errors);
        validateRequired(rowNumber, "商品链接", request.productLink(), errors);
        if (request.pricingAmount() != null && request.pricingAmount().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add(new AiProductImportErrorResponse(rowNumber, "定价", "定价必须大于0"));
        }
        if (request.priceRedlineAmount() != null && request.priceRedlineAmount().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add(new AiProductImportErrorResponse(rowNumber, "价格红线", "价格红线必须大于0"));
        }
        if (request.pricingAmount() != null && request.priceRedlineAmount() != null
            && request.priceRedlineAmount().compareTo(request.pricingAmount()) > 0) {
            errors.add(new AiProductImportErrorResponse(rowNumber, "价格红线", "价格红线不能高于定价"));
        }
        tryUrl(rowNumber, "商品链接", request.productLink(), false, errors);
        tryUrl(rowNumber, "照片", request.photoUrl(), true, errors);
    }

    private void validateRequired(int rowNumber, String field, Object value, List<AiProductImportErrorResponse> errors) {
        if (value == null || (value instanceof String s && s.isBlank())) {
            errors.add(new AiProductImportErrorResponse(rowNumber, field, field + "不能为空"));
        }
    }

    private void validateAmount(
        int rowNumber,
        String rawValue,
        BigDecimal parsedValue,
        String field,
        List<AiProductImportErrorResponse> errors
    ) {
        if (rawValue == null || rawValue.isBlank()) {
            errors.add(new AiProductImportErrorResponse(rowNumber, field, field + "不能为空"));
            return;
        }
        if (parsedValue == null) {
            errors.add(new AiProductImportErrorResponse(rowNumber, field, field + "格式不正确"));
        }
    }

    private void tryUrl(int rowNumber, String field, String value, boolean allowBlank, List<AiProductImportErrorResponse> errors) {
        if ((value == null || value.isBlank()) && allowBlank) {
            return;
        }
        if (value == null || value.isBlank()) {
            errors.add(new AiProductImportErrorResponse(rowNumber, field, field + "不能为空"));
            return;
        }
        try {
            URI uri = new URI(value.trim());
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                errors.add(new AiProductImportErrorResponse(rowNumber, field, field + "必须为http或https链接"));
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                errors.add(new AiProductImportErrorResponse(rowNumber, field, field + "格式不合法"));
            }
        } catch (URISyntaxException ignored) {
            errors.add(new AiProductImportErrorResponse(rowNumber, field, field + "格式不合法"));
        }
    }

    private boolean hasRowErrors(int rowNumber, List<AiProductImportErrorResponse> errors) {
        return errors.stream().anyMatch(error -> error.rowNumber() == rowNumber);
    }

    private CreateAiProductRequest buildRequest(
        String name,
        String description,
        String photoUrl,
        String pricing,
        String priceRedline,
        String productLink
    ) {
        return new CreateAiProductRequest(
            name == null ? null : name.trim(),
            description == null ? null : description.trim(),
            null,
            null,
            blankToNull(photoUrl),
            parseAmount(pricing).value(),
            parseAmount(priceRedline).value(),
            productLink == null ? null : productLink.trim(),
            List.of()
        );
    }

    private ParsedAmount parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ParsedAmount(raw, null);
        }
        String normalized = raw.replace("¥", "")
            .replace(",", "")
            .replace("，", "")
            .trim();
        try {
            return new ParsedAmount(raw, new BigDecimal(normalized).setScale(2, java.math.RoundingMode.HALF_UP));
        } catch (NumberFormatException e) {
            return new ParsedAmount(raw, null);
        }
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String readCsvValue(CSVRecord record, Map<String, Integer> headerMap, String header) {
        if (!headerMap.containsKey(header)) {
            return null;
        }
        return record.get(header);
    }

    private void validateRequiredHeaders(Iterable<String> headers) {
        List<String> missingHeaders = new ArrayList<>();
        for (String requiredHeader : REQUIRED_HEADERS) {
            boolean present = false;
            for (String header : headers) {
                if (requiredHeader.equals(header)) {
                    present = true;
                    break;
                }
            }
            if (!present) {
                missingHeaders.add(requiredHeader);
            }
        }
        if (!missingHeaders.isEmpty()) {
            throw invalidImport("导入文件缺少必填表头", 0, missingHeaders.stream()
                .map(header -> new AiProductImportErrorResponse(1, header, "缺少表头"))
                .toList());
        }
    }

    private Map<String, Integer> parseHeader(Row row, DataFormatter formatter) {
        Map<String, Integer> headerMap = new LinkedHashMap<>();
        for (Cell cell : row) {
            String value = formatter.formatCellValue(cell);
            if (value != null && !value.isBlank()) {
                headerMap.put(value.trim(), cell.getColumnIndex());
            }
        }
        return headerMap;
    }

    private String readCell(Row row, Integer index, DataFormatter formatter) {
        if (index == null) {
            return null;
        }
        Cell cell = row.getCell(index);
        if (cell == null) {
            return null;
        }
        return formatter.formatCellValue(cell);
    }

    private boolean isBlankRow(Row row, DataFormatter formatter) {
        for (Cell cell : row) {
            if (cell.getCellType() != CellType.BLANK && !formatter.formatCellValue(cell).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private AiProductImportException invalidImport(String message, int totalRows, List<AiProductImportErrorResponse> errors) {
        return new AiProductImportException(
            message,
            new AiProductImportResponse(
                List.of(),
                new AiProductImportSummaryResponse(totalRows, 0, totalRows),
                errors
            )
        );
    }

    private AiProductResponse toResponse(AiProduct product) {
        return new AiProductResponse(
            product.getId(),
            product.getPhotoAssetId(),
            product.getPhotoUrl(),
            product.getName(),
            product.getDescription(),
            "¥" + product.getPricingAmount().stripTrailingZeros().toPlainString(),
            "¥" + product.getPriceRedlineAmount().stripTrailingZeros().toPlainString(),
            product.getCreatorName(),
            product.getUpdatedTime().format(DATE_FORMATTER),
            product.getProductLink(),
            aiProductService.deserializeKeywords(product.getTriggerKeywords()),
            product.getStatus().name(),
            product.getSource().name()
        );
    }

    private static String resolveAuditActorId(String operatorName) {
        if (operatorName == null || operatorName.isBlank()) {
            return "system";
        }
        return operatorName.trim();
    }

    private record RowData(int rowNumber, String pricingRaw, String priceRedlineRaw, CreateAiProductRequest request) {}

    private record ParsedAmount(String raw, BigDecimal value) {}
}
