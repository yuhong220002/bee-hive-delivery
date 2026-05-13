package com.xiaoyi.integration.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Singleton;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Singleton
public class IntegrationJsonUtils {
    private final ObjectMapper objectMapper;

    public IntegrationJsonUtils(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode readTree(String payloadJson) {
        try {
            return objectMapper.readTree(payloadJson == null ? "{}" : payloadJson);
        } catch (Exception e) {
            throw new IllegalArgumentException("payload_json不是合法JSON", e);
        }
    }

    public String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("JSON序列化失败", e);
        }
    }

    public String text(JsonNode root, String pointer) {
        JsonNode node = root.at(pointer);
        if (node.isMissingNode() || node.isNull()) {
            return null;
        }
        String value = node.asText();
        return value == null || value.isBlank() ? null : value;
    }

    public List<String> textArray(JsonNode root, String pointer) {
        JsonNode node = root.at(pointer);
        if (!node.isArray()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (JsonNode item : node) {
            if (item != null && !item.isNull()) {
                String value = item.asText();
                if (value != null && !value.isBlank()) {
                    result.add(value);
                }
            }
        }
        return result;
    }

    public BigDecimal decimal(JsonNode root, String pointer) {
        String text = text(root, pointer);
        return text == null ? null : new BigDecimal(text);
    }

    public Integer integer(JsonNode root, String pointer) {
        String text = text(root, pointer);
        return text == null ? null : Integer.valueOf(text);
    }

    public LocalDateTime dateTime(JsonNode root, String pointer) {
        return parseDateTime(text(root, pointer));
    }

    public LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        List<DateTimeFormatter> formatters = List.of(
            DateTimeFormatter.ISO_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        );
        for (DateTimeFormatter formatter : formatters) {
            try {
                if (formatter == DateTimeFormatter.ISO_DATE_TIME) {
                    return OffsetDateTime.parse(value, formatter).toLocalDateTime();
                }
                return LocalDateTime.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }
}
