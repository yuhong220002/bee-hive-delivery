package com.xiaoyi.common.util;

public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static int sanitizePage(Integer page) {
        return page == null || page < 0 ? 0 : page;
    }

    public static int sanitizeSize(Integer size, int defaultSize, int maxSize) {
        if (size == null || size <= 0) {
            return defaultSize;
        }
        return Math.min(size, maxSize);
    }

    public static int normalizeSort(Integer sort) {
        return sort == null ? 0 : sort;
    }

    public static String normalizeNullable(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException("长度不能超过" + maxLength + "字符");
        }
        return trimmed;
    }

    public static String normalizeRequired(String value, String message, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException("长度不能超过" + maxLength + "字符");
        }
        return trimmed;
    }

    public static String normalizeCode(String value, int maxLength) {
        return normalizeRequired(value, "code不能为空", maxLength).toLowerCase();
    }
}
