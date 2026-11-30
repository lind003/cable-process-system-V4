package com.cableprocesssystem.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

public class DataTypeConverter {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("-?\\d+(\\.\\d+)?");
    private static final DateTimeFormatter[] DATE_FORMATTERS = {
            DateTimeFormatter.ofPattern("yyyy-M-d H:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    };

    /**
     * 字符串转BigDecimal
     */
    public static BigDecimal toBigDecimal(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            String cleaned = value.trim();
            // 处理多个值的情况，取第一个
            if (cleaned.contains(" ")) {
                cleaned = cleaned.split("\\s+")[0];
            }
            // 处理范围值，取第一个
            if (cleaned.contains("-")) {
                cleaned = cleaned.split("-")[0].trim();
            }
            // 处理空值符号
            if ("/".equals(cleaned) || "—".equals(cleaned) || "NULL".equalsIgnoreCase(cleaned)) {
                return null;
            }
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 字符串转Integer
     */
    public static Integer toInteger(String value) {
        BigDecimal bd = toBigDecimal(value);
        return bd != null ? bd.intValue() : null;
    }

    /**
     * 字符串转Double
     */
    public static Double toDouble(String value) {
        BigDecimal bd = toBigDecimal(value);
        return bd != null ? bd.doubleValue() : null;
    }

    /**
     * 字符串转Boolean
     */
    public static Boolean toBoolean(String value) {
        if (value == null) {
            return false;
        }
        String trimmed = value.trim().toLowerCase();
        return "true".equals(trimmed) || "1".equals(trimmed) || "yes".equals(trimmed);
    }

    /**
     * 字符串转LocalDateTime
     */
    public static LocalDateTime toLocalDateTime(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }

        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDateTime.parse(dateStr.trim(), formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    /**
     * 判断字符串是否为数字
     */
    public static boolean isNumeric(String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        return NUMBER_PATTERN.matcher(value.trim()).matches();
    }

    /**
     * BigDecimal四舍五入保留指定小数位
     */
    public static BigDecimal round(BigDecimal value, int scale) {
        if (value == null) {
            return null;
        }
        return value.setScale(scale, RoundingMode.HALF_UP);
    }

    /**
     * 安全比较两个BigDecimal
     */
    public static int compare(BigDecimal v1, BigDecimal v2) {
        if (v1 == null && v2 == null) return 0;
        if (v1 == null) return -1;
        if (v2 == null) return 1;
        return v1.compareTo(v2);
    }
}